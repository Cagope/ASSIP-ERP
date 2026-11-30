package co.assip.erp.depositos.informes.tac.novedades_titulos.dto;

import java.util.List;

public record NovedadesTitulosTacGrupoDTO(NovedadesTitulosTacAgenciaDTO agencia,
    NovedadesTitulosTacResumenDTO resumen, List<NovedadesTitulosTacDetalleDTO> detalle) {}
