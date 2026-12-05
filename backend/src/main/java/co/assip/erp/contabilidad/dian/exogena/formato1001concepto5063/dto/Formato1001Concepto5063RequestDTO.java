package co.assip.erp.contabilidad.dian.exogena.formato1001concepto5063.dto;

import java.math.BigDecimal;

public record Formato1001Concepto5063RequestDTO(
    Integer idAgencia,
    Integer anio,
    BigDecimal topeMinimo
) {}
