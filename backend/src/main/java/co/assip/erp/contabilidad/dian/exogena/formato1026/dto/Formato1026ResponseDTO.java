package co.assip.erp.contabilidad.dian.exogena.formato1026.dto;

import java.math.BigDecimal;
import java.util.List;

public record Formato1026ResponseDTO(
    Formato1026RequestDTO solicitud,
    String codigoAgencia,
    int procesados,
    int excluidos,
    BigDecimal valorTotal,
    List<Formato1026FilaDTO> detalle
) {}
