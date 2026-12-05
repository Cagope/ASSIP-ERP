package co.assip.erp.cartera.gestion_cobro.informes.historial.dto;

import java.util.List;
import java.util.Map;

public record GestionesHistorialResumenDTO(
        Map<String, Object> indicadores,
        List<Map<String, Object>> compromisos,
        List<Map<String, Object>> detalle) {
}
