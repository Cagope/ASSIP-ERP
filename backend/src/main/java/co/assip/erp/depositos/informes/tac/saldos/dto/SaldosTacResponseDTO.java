package co.assip.erp.depositos.informes.tac.saldos.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record SaldosTacResponseDTO(LocalDate fechaCorte, List<SaldosTacAgenciaDTO> agencias, SaldosTacResumenDTO resumen, List<SaldosTacDetalleDTO> detalle, List<SaldosTacGrupoDTO> grupos) {}
