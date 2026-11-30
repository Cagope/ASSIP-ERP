package co.assip.erp.depositos.informes.estado_aportes_ahorros.dto;

import java.math.BigDecimal;
public record EstadoAportesAhorrosResumenDTO(long asociados, int cuentas, long zonas, long subzonas, BigDecimal aportes, BigDecimal ahorros) {}
