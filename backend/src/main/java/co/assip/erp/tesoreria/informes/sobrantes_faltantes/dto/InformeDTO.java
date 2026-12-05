package co.assip.erp.tesoreria.informes.sobrantes_faltantes.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record InformeDTO(
    List<Map<String, Object>> filas,
    long cantidadSobrantes,
    long cantidadFaltantes,
    BigDecimal sobrantes,
    BigDecimal faltantes,
    BigDecimal diferencia,
    BigDecimal valorAbsoluto
) {}
