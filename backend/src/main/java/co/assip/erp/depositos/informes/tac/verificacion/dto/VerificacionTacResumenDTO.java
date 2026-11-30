package co.assip.erp.depositos.informes.tac.verificacion.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record VerificacionTacResumenDTO(long cuentasCorto, BigDecimal saldoCorto, long cuentasLargo, BigDecimal saldoLargo, long totalCuentas, BigDecimal saldoTotal) {}
