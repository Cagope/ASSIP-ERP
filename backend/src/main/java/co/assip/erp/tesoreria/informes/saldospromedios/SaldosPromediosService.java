package co.assip.erp.tesoreria.informes.saldospromedios;

import co.assip.erp.tesoreria.informes.saldospromedios.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class SaldosPromediosService {
    private final SaldosPromediosRepository repository;

    private List<Integer> autorizadas(Integer agencia) {
        var ids = SecurityUtils.getAgencias().stream().distinct().toList();
        if (ids.isEmpty() || (agencia != null && agencia != 0 && !ids.contains(agencia))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada.");
        }
        return agencia == null || agencia == 0 ? ids : List.of(agencia);
    }

    public List<Map<String, Object>> agencias() {
        return repository.agencias(autorizadas(null));
    }

    public SaldosPromediosResponseDTO consultar(SaldosPromediosRequestDTO request) {
        var inicio = request.fechaInicial();
        var fin = request.fechaFinal();
        String grupo = request.grupo() == null ? "11" : request.grupo();
        String modalidad = request.modalidad() == null ? "RESUMIDO" : request.modalidad();
        if (inicio == null || fin == null || fin.isBefore(inicio) || fin.isAfter(LocalDate.now())
                || ChronoUnit.DAYS.between(inicio, fin) > 365
                || !List.of("11", "1105", "1110", "1115", "1120").contains(grupo)
                || !List.of("RESUMIDO", "DETALLADO").contains(modalidad)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros no válidos. Máximo 366 días.");
        }
        var bases = repository.bases(autorizadas(request.idAgencia()), inicio);
        var diarios = new ArrayList<Map<String, Object>>();
        for (var base : bases) {
            if (base.get("fecha_cierre") == null) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Sin cierre base para agencia " + base.get("codigo_agencia"));
            }
            diarios.addAll(repository.diarios(((Number) base.get("id_agencia")).intValue(),
                    ((Number) base.get("ano")).intValue(), ((Number) base.get("mes")).intValue(),
                    fecha(base.get("fecha_cierre")), inicio, fin, grupo));
        }
        // Agrupar primero por fecha; los extremos nunca se suman entre cuentas.
        var agrupados = new TreeMap<String, List<Map<String, Object>>>();
        for (var fila : diarios) {
            String codigo = fila.get("codigo_cuenta").toString();
            String clave = modalidad.equals("DETALLADO")
                    ? fila.get("codigo_agencia") + ":" + fila.get("id_catalogo_cuenta")
                    : codigo.startsWith("1110") ? codigo.substring(0, Math.min(8, codigo.length()))
                    : codigo.substring(0, 4);
            agrupados.computeIfAbsent(clave, k -> new ArrayList<>()).add(fila);
        }
        var filas = new ArrayList<Map<String, Object>>();
        for (var entrada : agrupados.entrySet()) {
            var serie = evolucion(entrada.getValue(), inicio, fin);
            var resumen = indicadores(serie);
            boolean activo = serie.stream().anyMatch(f -> valor(f, "saldo").signum() != 0
                    || valor(f, "debitos").signum() != 0 || valor(f, "creditos").signum() != 0
                    || valor(f, "saldo_inicial").signum() != 0);
            if (!activo) continue;
            var primera = entrada.getValue().get(0);
            if (modalidad.equals("DETALLADO")) {
                for (String campo : List.of("codigo_agencia", "nombre_agencia", "id_catalogo_cuenta",
                        "codigo_cuenta", "nombre_cuenta")) resumen.put(campo, primera.get(campo));
            } else {
                resumen.put("codigo_cuenta", entrada.getKey());
                resumen.put("nombre_cuenta", nombre(entrada.getKey()));
            }
            filas.add(resumen);
        }
        var evolucion = evolucion(diarios, inicio, fin);
        return new SaldosPromediosResponseDTO(inicio, fin, grupo, modalidad, "RECONSTRUIDO",
                bases, filas, indicadores(evolucion), evolucion, diarios);
    }

    private LocalDate fecha(Object valor) {
        return valor instanceof java.sql.Date d ? d.toLocalDate() : LocalDate.parse(valor.toString());
    }

    private BigDecimal valor(Map<String, Object> fila, String campo) {
        return new BigDecimal(fila.get(campo).toString());
    }

    private List<Map<String, Object>> evolucion(List<Map<String, Object>> diarios,
            LocalDate inicio, LocalDate fin) {
        var fechas = new TreeMap<LocalDate, Map<String, Object>>();
        for (LocalDate dia = inicio; !dia.isAfter(fin); dia = dia.plusDays(1)) {
            var fila = new LinkedHashMap<String, Object>();
            fila.put("fecha", dia);
            for (String campo : List.of("saldo_inicial", "debitos", "creditos", "saldo")) {
                fila.put(campo, BigDecimal.ZERO);
            }
            fechas.put(dia, fila);
        }
        for (var diario : diarios) {
            var fila = fechas.get(fecha(diario.get("fecha")));
            for (String campo : List.of("saldo_inicial", "debitos", "creditos", "saldo")) {
                fila.put(campo, valor(fila, campo).add(valor(diario, campo)));
            }
        }
        return new ArrayList<>(fechas.values());
    }

    private Map<String, Object> indicadores(List<Map<String, Object>> serie) {
        var resultado = new LinkedHashMap<String, Object>();
        var saldos = serie.stream().map(f -> valor(f, "saldo")).toList();
        resultado.put("dias", serie.size());
        resultado.put("saldo_inicial", serie.get(0).get("saldo_inicial"));
        resultado.put("saldo_final", saldos.get(saldos.size() - 1));
        resultado.put("saldo_promedio", saldos.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(serie.size()), 2, RoundingMode.HALF_UP));
        resultado.put("saldo_minimo", Collections.min(saldos));
        resultado.put("saldo_maximo", Collections.max(saldos));
        return resultado;
    }

    private String nombre(String codigo) {
        return switch (codigo) {
            case "1105" -> "CAJAS";
            case "1115" -> "EQUIVALENTES";
            case "1120" -> "EFECTIVO RESTRINGIDO";
            case "11100504" -> "BANCO DE BOGOTA";
            case "11100505" -> "BANCO POPULAR";
            case "11100506" -> "DAVIVIENDA";
            case "11101001" -> "COOPCENTRAL";
            default -> "ENTIDAD " + codigo;
        };
    }
}
