package co.assip.erp.contabilidad.dian.exogena.formato1020v7.dto;

import java.util.List;

public record Formato1020V7ResponseDTO(
    Formato1020V7RequestDTO solicitud, String codigoAgencia,
    int procesados, int renovaciones, int excluidos,
    List<Formato1020V7FilaDTO> detalle
) {}
