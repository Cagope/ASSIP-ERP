package co.assip.erp.tesoreria.informes.concentracionbancaria.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record ConcentracionBancariaResponseDTO(
        LocalDate fechaCorte,
        String grupo,
        String modalidad,
        String estado,
        BigDecimal total,
        List<Map<String, Object>> agencias,
        List<Map<String, Object>> cuentas,
        List<Map<String, Object>> filas,
        List<String> alertas,
        List<Map<String, Object>> bancos,
        BigDecimal hhi,
        BigDecimal top1,
        BigDecimal top2,
        LocalDate fechaComparativa,
        List<Map<String, Object>> cuentasComparativas,
        List<Map<String, Object>> historico
) {}
