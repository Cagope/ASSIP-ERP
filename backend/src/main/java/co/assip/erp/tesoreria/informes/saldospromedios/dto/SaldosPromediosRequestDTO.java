package co.assip.erp.tesoreria.informes.saldospromedios.dto;

import java.time.LocalDate;

public record SaldosPromediosRequestDTO(
        Integer idAgencia,
        LocalDate fechaInicial,
        LocalDate fechaFinal,
        String grupo,
        String modalidad) {}
