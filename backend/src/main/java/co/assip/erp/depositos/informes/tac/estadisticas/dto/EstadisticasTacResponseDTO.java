package co.assip.erp.depositos.informes.tac.estadisticas.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record EstadisticasTacResponseDTO(LocalDate fechaCorte, List<EstadisticasTacAgenciaDTO> agencias, EstadisticasTacResumenDTO resumen, List<EstadisticasTacDetalleDTO> detalle, List<EstadisticasTacGrupoDTO> grupos) {}
