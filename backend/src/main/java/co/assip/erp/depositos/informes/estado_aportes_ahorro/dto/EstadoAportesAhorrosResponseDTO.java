package co.assip.erp.depositos.informes.estado_aportes_ahorros.dto;

import java.util.List;
public record EstadoAportesAhorrosResponseDTO(String fecha, String estado, List<EstadoAportesAhorrosDetalleDTO> detalle, EstadoAportesAhorrosResumenDTO resumen) {}
