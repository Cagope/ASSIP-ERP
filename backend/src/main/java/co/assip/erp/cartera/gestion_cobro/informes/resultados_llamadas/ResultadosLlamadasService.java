package co.assip.erp.cartera.gestion_cobro.informes.resultados_llamadas;
import java.util.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import co.assip.erp.cartera.gestion_cobro.informes.resultados_llamadas.dto.*;

@Service
@RequiredArgsConstructor
public class ResultadosLlamadasService {
    private final ResultadosLlamadasRepository repository;

    public ResultadosLlamadasResumenDTO consultar(ResultadosLlamadasFiltroDTO f, List<Integer> agencias) {
        if (f.desde() == null || f.hasta() == null || f.desde().isAfter(f.hasta())) {
            throw new IllegalArgumentException("Rango de fechas inválido.");
        }
        if (f.tipoDeudor() != null && !f.tipoDeudor().isBlank() && !Set.of("P", "C").contains(f.tipoDeudor())) {
            throw new IllegalArgumentException("Tipo de deudor inválido.");
        }
        var filas = repository.consultar(f, agencias);
        var unicas = new LinkedHashMap<Object, Map<String, Object>>();
        var compromisos = new ArrayList<Map<String, Object>>();
        var seguimiento = new LinkedHashMap<Object, Map<String, Object>>();
        for (var fila : filas) {
            unicas.putIfAbsent(fila.get("control_gestion"), fila);
            if (fila.get("control_compromiso") != null) compromisos.add(limpiar(fila));
            Object fecha = fila.get("fecha_seguimiento");
            if (fecha != null && !LocalDate.parse(fecha.toString()).isAfter(f.hasta())) {
                var copia = limpiar(fila);
                String motivo = switch (fila.get("codigo_resultado").toString()) {
                    case "01" -> "COMPROMISO VENCIDO";
                    case "02" -> "CONTACTO SIN COMPROMISO";
                    case "03" -> "REINTENTAR LLAMADA";
                    case "06" -> "NUEVA LLAMADA ACORDADA";
                    case "07" -> "VERIFICAR RECAUDO";
                    case "04", "05", "08" -> "VERIFICAR DATOS DE CONTACTO";
                    default -> "REVISION MANUAL";
                };
                copia.put("motivo_seguimiento", motivo);
                copia.put("prioridad", Set.of("01", "06").contains(fila.get("codigo_resultado")) ? "ALTA" :
                    Set.of("02", "03", "07").contains(fila.get("codigo_resultado")) ? "MEDIA" : "REVISION");
                seguimiento.putIfAbsent(fila.get("control_gestion"), copia);
            }
        }
        var detalle = new ArrayList<>(unicas.values());
        var indicadores = resumen(detalle);
        indicadores.put("compromisos_pago", compromisos.size());
        indicadores.put("valor_compromisos", compromisos.stream().map(x -> new BigDecimal(x.get("valor_compromiso").toString())).reduce(BigDecimal.ZERO, BigDecimal::add));
        indicadores.put("pendientes_seguimiento", seguimiento.size());
        return new ResultadosLlamadasResumenDTO(indicadores, agrupar(detalle, "codigo_resultado", "resultado"),
            agrupar(detalle, "control_usuario", "funcionario"), agrupar(detalle, "codigo_agencia", "nombre_agencia"),
            detalle.stream().map(this::limpiar).toList(), new ArrayList<>(seguimiento.values()), compromisos);
    }

    private Map<String, Object> limpiar(Map<String, Object> fila) {
        var copia = new LinkedHashMap<>(fila);
        copia.keySet().removeIf(k -> k.startsWith("control_"));
        return copia;
    }

    private Map<String, Object> resumen(List<Map<String, Object>> filas) {
        var r = new LinkedHashMap<String, Object>();
        long conocidos = filas.stream().filter(x -> !"SIN_RESULTADO".equals(x.get("codigo_resultado"))).count();
        long efectivos = filas.stream().filter(x -> Boolean.TRUE.equals(x.get("contacto_efectivo"))).count();
        r.put("total_llamadas", filas.size());
        r.put("con_resultado", conocidos);
        r.put("sin_resultado", filas.size() - conocidos);
        r.put("contactos_efectivos", efectivos);
        r.put("sin_contacto_efectivo", conocidos - efectivos);
        r.put("efectividad", conocidos == 0 ? 0 : Math.round(10000.0 * efectivos / conocidos) / 100.0);
        r.put("creditos_gestionados", filas.stream().map(x -> x.get("control_credito")).distinct().count());
        r.put("personas_contactadas", filas.stream().filter(x -> Boolean.TRUE.equals(x.get("contacto_efectivo"))).map(x -> x.get("control_persona")).distinct().count());
        r.put("proximos_contactos", filas.stream().filter(x -> x.get("fecha_proximo_contacto") != null).count());
        return r;
    }

    private List<Map<String, Object>> agrupar(List<Map<String, Object>> filas, String clave, String etiqueta) {
        var grupos = new LinkedHashMap<Object, List<Map<String, Object>>>();
        for (var fila : filas) grupos.computeIfAbsent(fila.get(clave), k -> new ArrayList<>()).add(fila);
        var salida = new ArrayList<Map<String, Object>>();
        for (var grupo : grupos.values()) {
            var r = new LinkedHashMap<String, Object>();
            if (!clave.startsWith("control_")) r.put(clave, grupo.get(0).get(clave));
            r.put(etiqueta, grupo.get(0).get(etiqueta));
            r.putAll(resumen(grupo));
            salida.add(r);
        }
        return salida;
    }
}
