package co.assip.erp.depositos.informes.asociados_zona_estado.dto;

import java.util.List;
public record AsociadosZonaEstadoResponseDTO(String fecha, String estado, List<AsociadosZonaEstadoDetalleDTO> detalle, AsociadosZonaEstadoResumenDTO resumen) {}
