package co.assip.erp.consultas.saldos_consolidados_edad.dto;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

public record SaldosConsolidadosEdadResponseDTO(LocalDate fechaCorte, String agencias, SaldosConsolidadosEdadResumenDTO resumen, List<SaldosConsolidadosEdadDetalleDTO> detalle, List<co.assip.erp.consultas.saldos_consolidados_edad.SaldosConsolidadosEdadRepository.Forma> formas) {}
