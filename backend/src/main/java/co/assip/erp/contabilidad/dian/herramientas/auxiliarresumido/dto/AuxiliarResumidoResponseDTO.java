package co.assip.erp.contabilidad.dian.herramientas.auxiliarresumido.dto;

import java.util.List;

public record AuxiliarResumidoResponseDTO(
        String agencia,
        AuxiliarResumidoTotalesDTO totales,
        List<AuxiliarResumidoFilaDTO> detalle,
        long cantidadAlertas
) {}
