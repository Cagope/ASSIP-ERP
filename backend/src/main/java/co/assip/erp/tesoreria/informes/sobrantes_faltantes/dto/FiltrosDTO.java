package co.assip.erp.tesoreria.informes.sobrantes_faltantes.dto;

import java.time.LocalDate;

public record FiltrosDTO(
    Integer agencia,
    Long caja,
    String cajero,
    String tipo,
    LocalDate fechaInicial,
    LocalDate fechaFinal
) {}
