package co.assip.erp.depositos.informes.tac.estadisticas.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record EstadisticasTacResumenDTO(long cuentasCorto, BigDecimal saldoCorto, long cuentasLargo, BigDecimal saldoLargo, long totalCuentas, BigDecimal saldoTotal, long alDia, long vencidas, long sinCalculo, long cuotasVencidas, BigDecimal valorFaltante, BigDecimal valorEsperado) {}
