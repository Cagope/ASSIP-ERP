package co.assip.erp.tesoreria.informes.cheques_caja.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ChequesCajaResumenDTO(
    long recibidos,
    BigDecimal valorRecibidos,
    long consignados,
    BigDecimal valorConsignados,
    long sinConfirmacion,
    BigDecimal valorSinConfirmacion,
    long total,
    BigDecimal valorTotal
) {}
