package co.assip.erp.tesoreria.informes.limites_efectivo;

import co.assip.erp.tesoreria.informes.limites_efectivo.dto.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LimitesEfectivoService {
    private final LimitesEfectivoRepository repository;

    public LimitesEfectivoService(LimitesEfectivoRepository repository) {
        this.repository = repository;
    }

    public List<Map<String, Object>> agencias(List<Integer> autorizadas) {
        return repository.agencias(autorizadas);
    }

    public LimitesEfectivoFiltrosDTO normalizar(LimitesEfectivoFiltrosDTO f) {
        String modalidad = f.modalidad() == null ? "FECHA" : f.modalidad();
        String tipo = f.tipoCaja() == null ? "TODAS" : f.tipoCaja();
        String estado = f.estado() == null ? "TODOS" : f.estado();
        if (!List.of("FECHA", "ULTIMA").contains(modalidad)
                || !List.of("TODAS", "OPERATIVA", "CONTROL").contains(tipo)
                || !List.of("TODOS", "NORMAL", "EXCESO", "DEFICIT", "SIN INFORMACION").contains(estado)
                || ("FECHA".equals(modalidad) && f.fecha() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros no válidos");
        }
        return new LimitesEfectivoFiltrosDTO(f.agencia(), modalidad,
                f.fecha() == null ? LocalDate.now() : f.fecha(), tipo, estado);
    }

    public List<Integer> seleccion(LimitesEfectivoFiltrosDTO f, List<Integer> autorizadas) {
        int agencia = f.agencia() == null ? 0 : f.agencia();
        if (agencia != 0 && !autorizadas.contains(agencia)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        return agencia == 0 ? autorizadas : List.of(agencia);
    }

    public LimitesEfectivoInformeDTO consultar(LimitesEfectivoFiltrosDTO f, List<Integer> agencias) {
        List<Map<String, Object>> filas = new ArrayList<>();
        for (var original : repository.consultar(f, agencias)) {
            Map<String, Object> r = new LinkedHashMap<>(original);
            BigDecimal total = valor(r, "efectivo_total");
            BigDecimal vent = valor(r, "saldo_ventanilla");
            boolean operativa = "OPERATIVA".equals(r.get("tipo_caja"));
            r.put("saldo_caja_interna", total == null ? null :
                    operativa ? (vent == null ? null : total.subtract(vent)) : total);
            BigDecimal excesoCaja = exceso(total, valor(r, "saldo_maximo_caja"));
            BigDecimal deficitCaja = deficit(total, valor(r, "saldo_minimo_caja"));
            BigDecimal excesoVent = operativa ? exceso(vent, valor(r, "limite_maximo_ventanilla")) : null;
            BigDecimal bajoFondo = operativa ? deficit(vent, valor(r, "fondo_sugerido_ventanilla")) : null;
            r.put("exceso_caja", excesoCaja);
            r.put("deficit_caja", deficitCaja);
            r.put("exceso_ventanilla", excesoVent);
            r.put("bajo_fondo_ventanilla", bajoFondo);
            boolean exceso = positivo(excesoCaja) || positivo(excesoVent);
            boolean deficit = positivo(deficitCaja) || positivo(bajoFondo);
            boolean sinInfo = total == null || excesoCaja == null || deficitCaja == null
                    || (operativa && (excesoVent == null || bajoFondo == null));
            r.put("estado_control", sinInfo ? "SIN INFORMACION" : exceso && deficit ? "EXCESO Y DEFICIT"
                    : exceso ? "EXCESO" : deficit ? "DEFICIT" : "NORMAL");
            r.put("observaciones", ((Number) r.get("provisiones_anteriores")).longValue() > 0
                    ? "Provisiones anteriores abiertas" : "");
            if ("TODOS".equals(f.estado()) || f.estado().equals(r.get("estado_control"))
                    || ("EXCESO".equals(f.estado()) && exceso)
                    || ("DEFICIT".equals(f.estado()) && deficit)) {
                filas.add(r);
            }
        }
        Map<String, Object> resumen = new LinkedHashMap<>();
        resumen.put("cajas", filas.size());
        resumen.put("normales", filas.stream().filter(r -> "NORMAL".equals(r.get("estado_control"))).count());
        resumen.put("excesos", filas.stream().filter(r -> positivo(valor(r, "exceso_caja"))
                || positivo(valor(r, "exceso_ventanilla"))).count());
        resumen.put("deficits", filas.stream().filter(r -> positivo(valor(r, "deficit_caja"))
                || positivo(valor(r, "bajo_fondo_ventanilla"))).count());
        resumen.put("sinInformacion", filas.stream().filter(r -> "SIN INFORMACION".equals(r.get("estado_control"))).count());
        resumen.put("sinProvision", filas.stream().filter(r -> "SIN PROVISION".equals(r.get("estado_provision"))).count());
        resumen.put("pendientesCierre", filas.stream().filter(r -> ((Number) r.get("provisiones_anteriores")).longValue() > 0).count());
        // No consolidar valores monetarios de jornadas distintas.
        if ("FECHA".equals(f.modalidad())) {
            for (String campo : List.of("efectivo_total", "exceso_caja", "deficit_caja", "exceso_ventanilla", "bajo_fondo_ventanilla")) {
                resumen.put(campo, filas.stream().map(r -> valor(r, campo)).filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
            }
        }
        return new LimitesEfectivoInformeDTO(filas, resumen);
    }

    private BigDecimal valor(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        return v == null ? null : new BigDecimal(v.toString());
    }

    private boolean positivo(BigDecimal v) {
        return v != null && v.signum() > 0;
    }

    private BigDecimal exceso(BigDecimal saldo, BigDecimal limite) {
        return saldo == null || limite == null ? null : saldo.subtract(limite).max(BigDecimal.ZERO);
    }

    private BigDecimal deficit(BigDecimal saldo, BigDecimal limite) {
        return saldo == null || limite == null ? null : limite.subtract(saldo).max(BigDecimal.ZERO);
    }
}
