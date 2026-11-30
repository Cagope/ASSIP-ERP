package co.assip.erp.depositos.informes.tac.estadisticas;
import co.assip.erp.depositos.informes.tac.estadisticas.dto.*;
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
public class EstadisticasTacService {
    private final EstadisticasTacRepository repo;
    private final UsuarioSesionService sesion;
    public List<EstadisticasTacAgenciaDTO> agencias() {
        return repo.agencias().stream().filter(a->sesion.perteneceA(a.id())).toList();
    }
    @Transactional(readOnly=true)
    public EstadisticasTacResponseDTO consultar(EstadisticasTacRequestDTO q) {
        if(q==null || q.agencia()==null || q.fechaCorte()==null || q.fechaCorte().isAfter(LocalDate.now(ZoneId.of("America/Bogota"))))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Verifique agencia y fecha de corte");
        var agencias=agencias().stream().filter(a->q.agencia()==0 || a.id().equals(q.agencia())).toList();
        if(agencias.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Agencia no autorizada");
        var detalle=repo.consultar(agencias.stream().map(EstadisticasTacAgenciaDTO::id).toList(),q.fechaCorte());
        var grupos = agencias.stream().map(a -> {
            var cuentas = detalle.stream().filter(d -> a.codigo().equals(d.agencia())).toList();
            return new EstadisticasTacGrupoDTO(a, resumir(cuentas), cuentas);
        }).toList();
        return new EstadisticasTacResponseDTO(q.fechaCorte(), agencias, resumir(detalle), detalle, grupos);
    }

    private EstadisticasTacResumenDTO resumir(List<EstadisticasTacDetalleDTO> detalle) {
        long corto=detalle.stream().filter(d->d.plazo()<=12).count();
        BigDecimal sc=detalle.stream().map(EstadisticasTacDetalleDTO::corto).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal sl=detalle.stream().map(EstadisticasTacDetalleDTO::largo).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new EstadisticasTacResumenDTO(corto, sc, detalle.size()-corto, sl, detalle.size(), sc.add(sl),
            detalle.stream().filter(d->d.cuotasVencidas()!=null && d.cuotasVencidas()==0).count(),
            detalle.stream().filter(d->d.cuotasVencidas()!=null && d.cuotasVencidas()>0).count(),
            detalle.stream().filter(d->d.cuotasVencidas()==null).count(),
            detalle.stream().map(EstadisticasTacDetalleDTO::cuotasVencidas).filter(Objects::nonNull).mapToLong(Long::longValue).sum(),
            detalle.stream().map(EstadisticasTacDetalleDTO::valorFaltante).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add),
            detalle.stream().filter(d->d.cuotasVencidas()!=null).map(d->d.cuota().multiply(BigDecimal.valueOf(d.cuotasEsperadas()))).reduce(BigDecimal.ZERO,BigDecimal::add));
    }
}
