package co.assip.erp.contabilidad.dian.exogena.formato1019v9.dto;

import java.math.BigDecimal;
import java.util.List;

public record Formato1019V9ResponseDTO(
    Formato1019V9RequestDTO solicitud,
    String codigoAgencia,
    int procesados,
    int excluidos,
    BigDecimal valorTotal,
    List<Formato1019V9FilaDTO> detalle
) {}
