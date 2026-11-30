package co.assip.erp.depositos.informes.asociados_zona_estado.dto;

import java.math.BigDecimal;
public record AsociadosZonaEstadoResumenDTO(long asociados, int cuentas, long zonas, long subzonas, BigDecimal aportes) {}
