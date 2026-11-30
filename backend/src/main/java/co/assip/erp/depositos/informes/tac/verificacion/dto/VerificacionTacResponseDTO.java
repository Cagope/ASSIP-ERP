package co.assip.erp.depositos.informes.tac.verificacion.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record VerificacionTacResponseDTO(LocalDate fechaCorte, List<VerificacionTacAgenciaDTO> agencias, VerificacionTacResumenDTO resumen, List<VerificacionTacDetalleDTO> detalle, List<VerificacionTacGrupoDTO> grupos) {}
