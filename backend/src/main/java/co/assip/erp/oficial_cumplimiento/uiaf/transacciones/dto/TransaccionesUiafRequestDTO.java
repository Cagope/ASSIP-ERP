package co.assip.erp.oficial_cumplimiento.uiaf.transacciones.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Periodo mensual del informe UIAF Transacciones.
 * idAgencia es opcional: null representa el consolidado autorizado.
 * La agencia siempre debe validarse contra la sesion JWT en el servicio.
 */
public record TransaccionesUiafRequestDTO(
        @NotNull @Min(2020) @Max(2100) Integer anio,
        @NotNull @Min(1) @Max(12) Integer mes,
        Integer idAgencia
) {
}
