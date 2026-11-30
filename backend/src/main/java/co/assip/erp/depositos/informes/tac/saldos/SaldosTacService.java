package co.assip.erp.depositos.informes.tac.saldos;
import co.assip.erp.depositos.informes.tac.saldos.dto.*;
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
public class SaldosTacService {
    private final SaldosTacRepository repo;
    private final UsuarioSesionService sesion;
    public List<SaldosTacAgenciaDTO> agencias() {
        return repo.agencias().stream().filter(a->sesion.perteneceA(a.id())).toList();
    }
    @Transactional(readOnly=true)
    public SaldosTacResponseDTO consultar(SaldosTacRequestDTO q) {
        if(q==null || q.agencia()==null || q.fechaCorte()==null || q.fechaCorte().isAfter(LocalDate.now(ZoneId.of("America/Bogota"))))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Verifique agencia y fecha de corte");
        var agencias=agencias().stream().filter(a->q.agencia()==0 || a.id().equals(q.agencia())).toList();
        if(agencias.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Agencia no autorizada");
        var detalle=repo.consultar(agencias.stream().map(SaldosTacAgenciaDTO::id).toList(),q.fechaCorte());
        var grupos = agencias.stream().map(a -> {
            var cuentas = detalle.stream().filter(d -> a.codigo().equals(d.agencia())).toList();
            return new SaldosTacGrupoDTO(a, resumir(cuentas), cuentas);
        }).toList();
        return new SaldosTacResponseDTO(q.fechaCorte(), agencias, resumir(detalle), detalle, grupos);
    }

    private SaldosTacResumenDTO resumir(List<SaldosTacDetalleDTO> detalle) {
        long corto=detalle.stream().filter(d->d.plazo()<=12).count();
        BigDecimal sc=detalle.stream().map(SaldosTacDetalleDTO::corto).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal sl=detalle.stream().map(SaldosTacDetalleDTO::largo).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new SaldosTacResumenDTO(corto, sc, detalle.size()-corto, sl, detalle.size(), sc.add(sl));
    }
}
