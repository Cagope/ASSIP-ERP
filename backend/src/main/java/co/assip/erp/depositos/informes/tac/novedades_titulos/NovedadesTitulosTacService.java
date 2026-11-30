package co.assip.erp.depositos.informes.tac.novedades_titulos;
import co.assip.erp.depositos.informes.tac.novedades_titulos.dto.*;
import java.util.*;
import java.time.*;
import java.math.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
@Service
@RequiredArgsConstructor
public class NovedadesTitulosTacService {
    private final NovedadesTitulosTacRepository repo;
    private final UsuarioSesionService sesion;
    public List<NovedadesTitulosTacAgenciaDTO> agencias() {
        return repo.agencias().stream().filter(a->sesion.perteneceA(a.id())).toList();
    }
    @Transactional(readOnly=true)
    public NovedadesTitulosTacResponseDTO consultar(NovedadesTitulosTacRequestDTO q) {
        if(q==null || q.agencia()==null || q.fechaInicial()==null || q.fechaFinal()==null || q.fechaInicial().isAfter(q.fechaFinal()) || q.tipo()==null || !Set.of("NUEVOS","A VENCER","RETIRADOS").contains(q.tipo()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Verifique agencia, tipo y rango de fechas");
        var agencias=agencias().stream().filter(a->q.agencia()==0 || a.id().equals(q.agencia())).toList();
        if(agencias.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Agencia no autorizada");
        var detalle=repo.consultar(agencias.stream().map(NovedadesTitulosTacAgenciaDTO::id).toList(),q.fechaInicial(),q.fechaFinal(),q.tipo());
        var grupos = agencias.stream().map(a -> {
            var cuentas = detalle.stream().filter(d -> a.codigo().equals(d.agencia())).toList();
            return new NovedadesTitulosTacGrupoDTO(a, resumir(cuentas), cuentas);
        }).toList();
        return new NovedadesTitulosTacResponseDTO(q.fechaInicial(),q.fechaFinal(),q.tipo(), agencias, resumir(detalle), detalle, grupos);
    }

    private NovedadesTitulosTacResumenDTO resumir(List<NovedadesTitulosTacDetalleDTO> detalle) {
        long corto=detalle.stream().filter(d->d.plazo()<=12).count();
        BigDecimal sc=detalle.stream().map(NovedadesTitulosTacDetalleDTO::corto).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal sl=detalle.stream().map(NovedadesTitulosTacDetalleDTO::largo).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new NovedadesTitulosTacResumenDTO(corto, sc, detalle.size()-corto, sl, detalle.size(), sc.add(sl));
    }
}
