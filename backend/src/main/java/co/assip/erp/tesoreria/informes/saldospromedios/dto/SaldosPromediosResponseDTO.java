package co.assip.erp.tesoreria.informes.saldospromedios.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record SaldosPromediosResponseDTO(
        LocalDate fechaInicial,
        LocalDate fechaFinal,
        String grupo,
        String modalidad,
        String estado,
        List<Map<String, Object>> agencias,
        List<Map<String, Object>> filas,
        Map<String, Object> total,
        List<Map<String, Object>> evolucion,
        List<Map<String, Object>> diarios) {}
