package co.assip.erp.cartera.gestion_cobro.informes.cartera_abogados.dto;

import java.util.List;
import java.util.Map;

public record CarteraAbogadosResumenDTO(
        Map<String, Object> indicadores,
        List<Map<String, Object>> porAbogado,
        List<Map<String, Object>> porAgencia,
        List<Map<String, Object>> recuperacion,
        List<Map<String, Object>> seguimiento,
        List<Map<String, Object>> detalle) {}
