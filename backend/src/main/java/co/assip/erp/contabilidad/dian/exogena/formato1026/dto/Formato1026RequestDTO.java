package co.assip.erp.contabilidad.dian.exogena.formato1026.dto;

import java.time.LocalDate;
import java.math.BigDecimal;

public record Formato1026RequestDTO(
    Integer idAgencia,
    LocalDate fechaInicial,
    LocalDate fechaFinal,
    BigDecimal topeMinimo
) {}
