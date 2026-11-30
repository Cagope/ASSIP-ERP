package co.assip.erp.depositos.informes.tac.saldos.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record SaldosTacResumenDTO(long cuentasCorto, BigDecimal saldoCorto, long cuentasLargo, BigDecimal saldoLargo, long totalCuentas, BigDecimal saldoTotal) {}
