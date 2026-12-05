package co.assip.erp.tesoreria.informes.cuentas_compensatorias.dto;

import java.time.LocalDate;

public record CuentasCompensatoriasRequestDTO(
        Integer idAgencia,
        LocalDate fechaInicial,
        LocalDate fechaFinal,
        String grupo,
        String modalidad) {}
