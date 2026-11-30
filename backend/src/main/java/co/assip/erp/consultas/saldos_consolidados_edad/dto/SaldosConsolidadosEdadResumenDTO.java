package co.assip.erp.consultas.saldos_consolidados_edad.dto;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

public record SaldosConsolidadosEdadResumenDTO(int asociados, BigDecimal aportes, BigDecimal demasAhorros, BigDecimal cdats, BigDecimal cartera, java.util.Map<String, BigDecimal> saldosPorForma) {}
