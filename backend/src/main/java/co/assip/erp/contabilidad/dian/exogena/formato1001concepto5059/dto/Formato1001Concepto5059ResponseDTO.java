package co.assip.erp.contabilidad.dian.exogena.formato1001concepto5059.dto;

import java.math.BigDecimal;
import java.util.List;

public record Formato1001Concepto5059ResponseDTO(
    Formato1001Concepto5059RequestDTO solicitud,
    String codigoAgencia,
    String nombreAgencia,
    int asociados,
    BigDecimal totalRevalorizacion,
    List<Formato1001Concepto5059FilaDTO> detalle
) {}
