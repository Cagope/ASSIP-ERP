package co.assip.erp.nomina.analisis.dashboard_nomina.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record AlertasNominaDTO(
        long totalAlertas,
        Map<String, Long> resumen,
        List<Alerta> detalle) {

    public record Alerta(
            String agencia,
            String documento,
            String nombre,
            String cargo,
            String codigo,
            String prioridad,
            LocalDate fecha,
            Integer dias,
            String observacion) {
    }
}
