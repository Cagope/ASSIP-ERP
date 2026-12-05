package co.assip.erp.cdat.informes.nuevos_vencer;
import co.assip.erp.cdat.informes.nuevos_vencer.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.time.*;
import java.math.*;
@Service
@RequiredArgsConstructor
public class CdatNuevosVencerService {
    private final CdatNuevosVencerRepository repository;
    private List<Integer> ids(Integer agencia) {
        var ids = SecurityUtils.getAgencias();
        if (ids.isEmpty() || (agencia != null && !ids.contains(agencia))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        return agencia == null ? ids : List.of(agencia);
    }
    public List<Map<String,Object>> agencias() { return repository.agencias(ids(null)); }
    @Transactional(readOnly = true)
    public CdatNuevosVencerResponseDTO consultar(CdatNuevosVencerRequestDTO r) {
        String tipo = r.tipo() == null ? "NUEVOS" : r.tipo().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("NUEVOS", "CANCELADOS", "POR_VENCER", "VENCIDOS").contains(tipo)
                || r.desde() == null || r.hasta() == null || r.desde().isAfter(r.hasta())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo o rango de fechas inválido");
        }
        var agencias = ids(r.idAgencia());
        var hoy = LocalDate.now(ZoneId.of("America/Bogota"));
        boolean comparar = Boolean.TRUE.equals(r.comparar());
        boolean incluirVencidos = "POR_VENCER".equals(tipo)
                && !Boolean.FALSE.equals(r.incluirVencidos());
        var solicitud = new CdatNuevosVencerRequestDTO(
                r.idAgencia(), tipo, r.desde(), r.hasta(), comparar, incluirVencidos);
        var detalle = repository.detalle(agencias, tipo, r.desde(), r.hasta(), hoy, incluirVencidos);
        List<Map<String,Object>> anterior = List.of();
        Map<String,Object> resumenAnterior = null;
        String aviso = null;
        if (comparar) {
            if (Set.of("POR_VENCER", "VENCIDOS").contains(tipo)) {
                aviso = "Comparativo no disponible: no se ha definido una fuente histórica comparable para esta modalidad.";
            } else {
                anterior = repository.detalle(agencias, tipo, r.desde().minusYears(1), r.hasta().minusYears(1), hoy, false);
                resumenAnterior = resumen(anterior);
            }
        }
        return new CdatNuevosVencerResponseDTO(solicitud, detalle, resumen(detalle), anterior, resumenAnterior, aviso);
    }
    private BigDecimal numero(Object v) { return v == null ? BigDecimal.ZERO : new BigDecimal(v.toString()); }
    private Map<String,Object> resumen(List<Map<String,Object>> filas) {
        BigDecimal total = BigDecimal.ZERO, ponderado = BigDecimal.ZERO, baseTasa = BigDecimal.ZERO;
        Set<Object> titulares = new HashSet<>();
        for (var fila : filas) {
            BigDecimal valor = numero(fila.get("valor_informe"));
            total = total.add(valor);
            if (fila.get("id_datos_personal") != null) titulares.add(fila.get("id_datos_personal"));
            if (fila.get("tasa_nominal_anual") != null && valor.signum() > 0) {
                ponderado = ponderado.add(valor.multiply(numero(fila.get("tasa_nominal_anual"))));
                baseTasa = baseTasa.add(valor);
            }
        }
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("cantidad", filas.size());
        m.put("titulares", titulares.size());
        m.put("valor", total);
        m.put("valorPromedio", filas.isEmpty() ? null : total.divide(BigDecimal.valueOf(filas.size()), 2, RoundingMode.HALF_UP));
        m.put("tasaPonderada", baseTasa.signum() == 0 ? null : ponderado.divide(baseTasa, 6, RoundingMode.HALF_UP));
        return m;
    }
}
