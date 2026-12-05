package co.assip.erp.cartera.gestion_cobro.informes.seguimiento_cartas;
import java.util.*;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import co.assip.erp.cartera.gestion_cobro.informes.seguimiento_cartas.dto.*;

@Service
@RequiredArgsConstructor
public class SeguimientoCartasService {
    private final SeguimientoCartasRepository repository;

    public SeguimientoCartasResumenDTO consultar(SeguimientoCartasFiltroDTO f, List<Integer> agencias) {
        if (f.desde() == null || f.hasta() == null || f.desde().isAfter(f.hasta())) {
            throw new IllegalArgumentException("Rango de fechas inválido.");
        }
        if (f.tipoDeudor() != null && !f.tipoDeudor().isBlank() && !Set.of("P", "C").contains(f.tipoDeudor())) {
            throw new IllegalArgumentException("Tipo de deudor inválido.");
        }
        var filas = repository.consultar(f, agencias);
        // Evolución por crédito: última carta real, no una carta anterior seleccionada por el filtro.
        var evolucion = filas.stream().filter(x -> ((Number)x.get("control_orden")).longValue() == 1).toList();
        var seguimiento = evolucion.stream().filter(x -> "A".equals(x.get("codigo_estado_cartera"))
            && x.get("saldo_actual") instanceof Number saldo && saldo.doubleValue() > 0).toList();
        var indicadores = resumen(filas);
        indicadores.put("creditos_evaluados", evolucion.size());
        indicadores.put("normalizados", contar(evolucion, "estado_evolucion", "NORMALIZADO"));
        indicadores.put("mejoraron", contar(evolucion, "estado_evolucion", "MEJORO"));
        indicadores.put("avanzar_etapa", contar(seguimiento, "estado_seguimiento", "AVANZAR ETAPA"));
        indicadores.put("remitidos", contar(seguimiento, "estado_seguimiento", "REMITIDO A ABOGADO"));
        indicadores.put("mantienen_etapa", contar(seguimiento, "estado_seguimiento", "MANTIENE ETAPA"));
        indicadores.put("continuan_mora", seguimiento.stream().filter(x -> x.get("mora_actual") instanceof Number n && n.longValue() > 0).count());
        return new SeguimientoCartasResumenDTO(indicadores, agrupar(filas, "codigo_gestion", "tipo_gestion"),
            agrupar(filas, "control_usuario", "funcionario"), agrupar(filas, "codigo_agencia", "nombre_agencia"),
            filas.stream().map(this::limpiar).toList(), seguimiento.stream().map(this::limpiar).toList(),
            evolucion.stream().map(this::limpiar).toList());
    }

    private long contar(List<Map<String, Object>> filas, String clave, String valor) {
        return filas.stream().filter(x -> valor.equals(x.get(clave))).count();
    }

    private Map<String, Object> limpiar(Map<String, Object> fila) {
        var copia = new LinkedHashMap<>(fila);
        copia.keySet().removeIf(k -> k.startsWith("control_"));
        return copia;
    }

    private Map<String, Object> resumen(List<Map<String, Object>> filas) {
        var r = new LinkedHashMap<String, Object>();
        r.put("total_cartas", filas.size());
        r.put("cartas_titulares", contar(filas, "tipo_deudor", "P"));
        r.put("cartas_codeudores", contar(filas, "tipo_deudor", "C"));
        r.put("creditos_gestionados", filas.stream().map(x -> x.get("control_credito")).distinct().count());
        r.put("personas_gestionadas", filas.stream().map(x -> x.get("control_persona")).distinct().count());
        return r;
    }

    private List<Map<String, Object>> agrupar(List<Map<String, Object>> filas, String clave, String etiqueta) {
        var grupos = new LinkedHashMap<Object, List<Map<String, Object>>>();
        for (var fila : filas) {
            grupos.computeIfAbsent(fila.get(clave), k -> new ArrayList<>()).add(fila);
        }
        var salida = new ArrayList<Map<String, Object>>();
        for (var grupo : grupos.values()) {
            var r = new LinkedHashMap<String, Object>();
            if (!clave.startsWith("control_")) {
                r.put(clave, grupo.get(0).get(clave));
            }
            r.put(etiqueta, grupo.get(0).get(etiqueta));
            r.putAll(resumen(grupo));
            salida.add(r);
        }
        return salida;
    }
}
