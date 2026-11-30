package co.assip.erp.depositos.informes.tac.estadisticas.dto;

import java.util.List;

public record EstadisticasTacGrupoDTO(EstadisticasTacAgenciaDTO agencia,
    EstadisticasTacResumenDTO resumen, List<EstadisticasTacDetalleDTO> detalle) {}
