package co.assip.erp.oficial_cumplimiento.uiaf.productos.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ProductosUiafRequestDTO(
        @NotNull @Min(2020) @Max(2100) Integer anio,
        @NotNull @Min(1) @Max(12) Integer mes
) {}
