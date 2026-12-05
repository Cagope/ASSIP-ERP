package co.assip.erp.contabilidad.dian.exogena.formato1001concepto5063.dto;

import java.math.BigDecimal;
import java.util.List;

public record Formato1001Concepto5063ResponseDTO(
    Formato1001Concepto5063RequestDTO solicitud,
    String codigoAgencia,
    String nombreAgencia,
    int asociados,
    BigDecimal totalIntereses,
    BigDecimal totalRetencion,
    List<Formato1001Concepto5063FilaDTO> detalle
) {}
