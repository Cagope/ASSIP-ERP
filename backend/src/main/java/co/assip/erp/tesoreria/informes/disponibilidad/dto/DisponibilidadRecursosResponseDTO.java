package co.assip.erp.tesoreria.informes.disponibilidad.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record DisponibilidadRecursosResponseDTO(
        LocalDate fechaCorte,
        String grupo,
        String modalidad,
        String estado,
        BigDecimal total,
        List<Map<String, Object>> agencias,
        List<Map<String, Object>> cuentas,
        List<Map<String, Object>> filas,
        List<String> alertas,
        LocalDate fechaComparativa,
        List<Map<String, Object>> cuentasComparativas
) {}
