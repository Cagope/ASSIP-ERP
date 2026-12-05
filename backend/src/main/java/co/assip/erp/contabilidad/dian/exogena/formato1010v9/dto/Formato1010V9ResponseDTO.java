package co.assip.erp.contabilidad.dian.exogena.formato1010v9.dto;

import java.math.BigDecimal;
import java.util.List;

public record Formato1010V9ResponseDTO(
    Formato1010V9RequestDTO solicitud,
    String codigoAgencia,
    String nombreAgencia,
    int asociados,
    BigDecimal totalAportes,
    List<Formato1010V9FilaDTO> detalle
) {}
