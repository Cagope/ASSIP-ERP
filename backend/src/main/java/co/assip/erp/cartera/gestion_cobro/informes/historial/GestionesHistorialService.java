package co.assip.erp.cartera.gestion_cobro.informes.historial;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import co.assip.erp.cartera.gestion_cobro.informes.historial.dto.*;

@Service
@RequiredArgsConstructor
public class GestionesHistorialService {
    private final GestionesHistorialRepository repository;

    public GestionesHistorialResumenDTO consultar(GestionesHistorialFiltroDTO f,
                                                     List<Integer> agencias) {
        if (f.desde() != null && f.hasta() != null && f.desde().isAfter(f.hasta())) {
            throw new IllegalArgumentException("Rango de fechas inválido.");
        }
        if (f.tipoDeudor() != null && !f.tipoDeudor().isBlank()
                && !Set.of("P", "C").contains(f.tipoDeudor())) {
            throw new IllegalArgumentException("Tipo de deudor inválido.");
        }
        if (f.modalidad() == null || !Set.of("CEDULA", "PAGARE").contains(f.modalidad())
                || f.valor() == null || !f.valor().trim().matches("[0-9]{1,30}")) {
            throw new IllegalArgumentException("Modalidad o número inválido.");
        }
        var filas = repository.detalle(f, agencias);
        var indicadores = resumen(filas);
        var compromisos = repository.compromisos(filas.stream()
                .map(x -> x.get("control_gestion")).toList());
        List<Map<String, Object>> parcial = new ArrayList<>();
        for (var compromiso : compromisos) {
            var gestion = filas.stream().filter(x -> Objects.equals(x.get("control_gestion"),
                    compromiso.get("control_gestion"))).findFirst().orElseThrow();
            var r = new LinkedHashMap<String, Object>();
            for (String k : List.of("codigo_agencia", "pagare", "documento_gestionado",
                    "nombre_gestionado", "fecha_gestion", "hora_gestion")) {
                r.put(k, gestion.get(k));
            }
            r.putAll(compromiso);
            r.remove("control_gestion");
            parcial.add(r);
        }
        indicadores.put("compromisos_pago", parcial.size());
        indicadores.put("remisiones_abogado", filas.stream()
                .filter(x -> "08".equals(x.get("codigo_gestion"))).count());
        // Los identificadores internos sirven únicamente para conteos distintos.
        List<Map<String, Object>> detalle = new ArrayList<>();
        for (var fila : filas) {
            var copia = new LinkedHashMap<>(fila);
            copia.put("compromisos", compromisos.stream()
                    .filter(x -> Objects.equals(x.get("control_gestion"), fila.get("control_gestion")))
                    .map(x -> { var c = new LinkedHashMap<>(x); c.remove("control_gestion"); return c; })
                    .toList());
            copia.keySet().removeIf(k -> k.startsWith("control_"));
            detalle.add(copia);
        }
        return new GestionesHistorialResumenDTO(indicadores, parcial, detalle);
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
