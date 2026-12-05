package co.assip.erp.cartera.gestion_cobro.informes.entre_fechas.dto;

import java.util.List;
import java.util.Map;

public record GestionesEntreFechasResumenDTO(
        Map<String, Object> indicadores,
        List<Map<String, Object>> porAgenciaGestion,
        List<Map<String, Object>> detalle) {
}
