package co.assip.erp.tesoreria.informes.operaciones_pendientes.dto;

import java.math.BigDecimal;

public record OperacionesPendientesResumenDTO(
    long operaciones, long pendientes, long parciales,
    long cantidadEntradas, long cantidadSalidas,
    BigDecimal entradas, BigDecimal salidas, BigDecimal valorPendiente,
    BigDecimal antiguedadPromedio, int mayorAntiguedad
) {}
