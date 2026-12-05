package co.assip.erp.cartera.gestion_cobro.informes.entre_fechas;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import co.assip.erp.cartera.gestion_cobro.informes.entre_fechas.dto.*;

@Service
@RequiredArgsConstructor
public class GestionesEntreFechasService {
    private final GestionesEntreFechasRepository repository;

    public GestionesEntreFechasResumenDTO consultar(GestionesEntreFechasFiltroDTO f,
                                                     List<Integer> agencias) {
        if (f.desde() == null || f.hasta() == null || f.desde().isAfter(f.hasta())) {
            throw new IllegalArgumentException("Rango de fechas inválido.");
        }
        if (f.tipoDeudor() != null && !f.tipoDeudor().isBlank()
                && !Set.of("P", "C").contains(f.tipoDeudor())) {
            throw new IllegalArgumentException("Tipo de deudor inválido.");
        }
        var filas = repository.detalle(f, agencias);
        var indicadores = resumen(filas);
        var grupos = new TreeMap<String, List<Map<String, Object>>>();
        for (var fila : filas) {
            String clave = fila.get("codigo_agencia") + "/" + fila.get("codigo_gestion");
            grupos.computeIfAbsent(clave, k -> new ArrayList<>()).add(fila);
        }
        List<Map<String, Object>> parcial = new ArrayList<>();
        for (var grupo : grupos.values()) {
            var r = new LinkedHashMap<String, Object>();
            for (String k : List.of("codigo_agencia", "nombre_agencia", "codigo_gestion", "tipo_gestion")) {
                r.put(k, grupo.get(0).get(k));
            }
            r.putAll(resumen(grupo));
            parcial.add(r);
        }
        // Los identificadores internos sirven únicamente para conteos distintos.
        List<Map<String, Object>> detalle = new ArrayList<>();
        for (var fila : filas) {
            var copia = new LinkedHashMap<>(fila);
            copia.keySet().removeIf(k -> k.startsWith("control_"));
            detalle.add(copia);
        }
        return new GestionesEntreFechasResumenDTO(indicadores, parcial, detalle);
    }

    private Map<String, Object> resumen(List<Map<String, Object>> filas) {
        var r = new LinkedHashMap<String, Object>();
        r.put("total_gestiones", filas.size());
        r.put("gestiones_titulares", filas.stream().filter(x -> "TITULAR".equals(x.get("tipo_deudor"))).count());
        r.put("gestiones_codeudores", filas.stream().filter(x -> "CODEUDOR".equals(x.get("tipo_deudor"))).count());
        r.put("creditos_gestionados", distintos(filas, "control_credito"));
        r.put("personas_gestionadas", distintos(filas, "control_persona"));
        r.put("usuarios_registradores", distintos(filas, "control_usuario"));
        r.put("agencias", distintos(filas, "codigo_agencia"));
        r.put("tipos_gestion", distintos(filas, "codigo_gestion"));
        return r;
    }

    private long distintos(List<Map<String, Object>> filas, String campo) {
        return filas.stream().map(x -> x.get(campo)).filter(Objects::nonNull).distinct().count();
    }
}
