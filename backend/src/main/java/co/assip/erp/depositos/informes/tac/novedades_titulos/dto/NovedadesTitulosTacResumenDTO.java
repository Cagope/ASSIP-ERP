package co.assip.erp.depositos.informes.tac.novedades_titulos.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record NovedadesTitulosTacResumenDTO(long cuentasCorto, BigDecimal saldoCorto, long cuentasLargo, BigDecimal saldoLargo, long totalCuentas, BigDecimal saldoTotal) {}
