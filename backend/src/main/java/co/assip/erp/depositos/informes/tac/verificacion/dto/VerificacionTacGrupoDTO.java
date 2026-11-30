package co.assip.erp.depositos.informes.tac.verificacion.dto;

import java.util.List;

public record VerificacionTacGrupoDTO(VerificacionTacAgenciaDTO agencia,
    VerificacionTacResumenDTO resumen, List<VerificacionTacDetalleDTO> detalle) {}
