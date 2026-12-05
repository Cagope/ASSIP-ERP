package co.assip.erp.contabilidad.dian.exogena.formato1001concepto5059.dto;

import java.math.BigDecimal;

public record Formato1001Concepto5059RequestDTO(
    Integer idAgencia,
    Integer anio,
    BigDecimal topeMinimo
) {}
