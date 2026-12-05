package co.assip.erp.contabilidad.dian.exogena.formato1019v9.dto;

import java.math.BigDecimal;

public record Formato1019V9RequestDTO(
    Integer idAgencia,
    Integer anio,
    Integer mes,
    BigDecimal topeSaldos,
    BigDecimal topeMovimientosCredito
) {}
