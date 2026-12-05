package co.assip.erp.tesoreria.informes.cuentas_compensatorias.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record CuentasCompensatoriasResponseDTO(
        LocalDate fechaInicial,
        LocalDate fechaFinal,
        String grupo,
        String modalidad,
        String estado,
        List<Map<String, Object>> agencias,
        List<Map<String, Object>> filas,
        Map<String, Object> total,
        Map<String, Object> totalOperativo,
        List<Map<String, Object>> evolucion,
        List<Map<String, Object>> diarios) {}
