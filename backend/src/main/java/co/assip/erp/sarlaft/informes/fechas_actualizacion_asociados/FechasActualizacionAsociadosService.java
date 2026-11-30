package co.assip.erp.sarlaft.informes.fechas_actualizacion_asociados;

import co.assip.erp.sarlaft.informes.fechas_actualizacion_asociados.dto.InformeFechasActualizacionAsociadosDTO;
import co.assip.erp.sarlaft.informes.fechas_actualizacion_asociados.dto.InformeFechasActualizacionAsociadosDTO.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class FechasActualizacionAsociadosService {
    private final FechasActualizacionAsociadosRepository repository;

    public List<Agencia> agencias() {
        return repository.agencias(SecurityUtils.getAgencias());
    }

    private List<Integer> seleccion(Integer idAgencia) {
        if (idAgencia == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccione agencia");
        var ids = agencias().stream().filter(a -> idAgencia == 0 || a.id().equals(idAgencia))
                .map(Agencia::id).toList();
        if (ids.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        return ids;
    }

    public List<LocalDate> periodos(Integer idAgencia) {
        return repository.periodos(seleccion(idAgencia));
    }

    @Transactional(readOnly = true)
    public InformeFechasActualizacionAsociadosDTO consultar(Solicitud q) {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Bogota"));
        if (q == null || q.ano() == null || q.mes() == null || q.ano() < 1900
                || q.ano() > hoy.getYear() || q.mes() < 1 || q.mes() > 12) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccione año y mes válidos");
        }
        var ids = seleccion(q.idAgencia());
        LocalDate corte = YearMonth.of(q.ano(), q.mes()).atEndOfMonth();
        if (corte.isAfter(hoy) || !repository.periodos(ids).contains(corte)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El período no está cerrado en todas las agencias seleccionadas");
        }
        var detalle = repository.consultar(ids, corte);
        long actualizados = 0, desactualizados = 0, sinFecha = 0, fechaFutura = 0;
        for (Detalle d : detalle) {
            LocalDate fecha = d.fechaActualizacion();
            if (fecha == null) sinFecha++;
            else if (fecha.isAfter(hoy)) fechaFutura++;
            else if (fecha.isBefore(hoy.minusDays(365))) desactualizados++;
            else actualizados++;
        }
        return new InformeFechasActualizacionAsociadosDTO(corte, hoy, q.idAgencia(),
                new Resumen(detalle.size(), actualizados, desactualizados, sinFecha, fechaFutura), detalle);
    }
}
