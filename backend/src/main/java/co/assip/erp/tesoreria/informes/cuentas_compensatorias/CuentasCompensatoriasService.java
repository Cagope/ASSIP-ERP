package co.assip.erp.tesoreria.informes.cuentas_compensatorias;

import co.assip.erp.tesoreria.informes.cuentas_compensatorias.dto.*;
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
public class CuentasCompensatoriasService {
    private final CuentasCompensatoriasRepository repository;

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

    public CuentasCompensatoriasResponseDTO consultar(CuentasCompensatoriasRequestDTO request) {
        var inicio = request.fechaInicial();
        var fin = request.fechaFinal();
        String grupo = request.grupo() == null ? "TODAS" : request.grupo();
        String modalidad = request.modalidad() == null ? "RESUMIDO" : request.modalidad();
        if (inicio == null || fin == null || fin.isBefore(inicio) || fin.isAfter(LocalDate.now())
                || ChronoUnit.DAYS.between(inicio, fin) > 365
                || !List.of("TODAS", "11101001002", "11101001005", "11101001006").contains(grupo)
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
                    : codigo;
            agrupados.computeIfAbsent(clave, k -> new ArrayList<>()).add(fila);
        }
        var filas = new ArrayList<Map<String, Object>>();
        for (var entrada : agrupados.entrySet()) {
            var serie = evolucion(entrada.getValue(), inicio, fin);
            var resumen = indicadores(serie);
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
        // El total operativo excluye los recursos trasladados al Banco República.
        var operativos = diarios.stream()
                .filter(f -> !"11101001006".equals(f.get("codigo_cuenta")))
                .toList();
        var evolucion = evolucion(diarios, inicio, fin);
        var totalOperativo = indicadores(evolucion(operativos, inicio, fin));
        return new CuentasCompensatoriasResponseDTO(inicio, fin, grupo, modalidad, "RECONSTRUIDO",
                bases, filas, indicadores(evolucion), totalOperativo, evolucion, diarios);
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
        BigDecimal entradas = serie.stream().map(f -> valor(f, "debitos"))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal salidas = serie.stream().map(f -> valor(f, "creditos"))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal dias = BigDecimal.valueOf(serie.size());
        resultado.put("entradas", entradas);
        resultado.put("salidas", salidas);
        resultado.put("movimiento_neto", entradas.subtract(salidas));
        resultado.put("promedio_entradas", entradas.divide(dias, 2, RoundingMode.HALF_UP));
        resultado.put("promedio_salidas", salidas.divide(dias, 2, RoundingMode.HALF_UP));
        return resultado;
    }

    private String nombre(String codigo) {
        return switch (codigo) {
            case "11101001002" -> "COMPENSACIÓN TARJETAS";
            case "11101001005" -> "CORRIENTE BRE-B";
            case "11101001006" -> "BANCO REPÚBLICA BRE-B";
            default -> "ENTIDAD " + codigo;
        };
    }
}
