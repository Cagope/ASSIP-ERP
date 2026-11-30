
package co.assip.erp.contabilidad.analisis.dashboard_contable.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DashboardContableRequestDTO {

    // =========================================================
    // TIPO DE DASHBOARD
    // =========================================================

    /**
     * Valores permitidos:
     *
     * GERENCIAL
     * BALANCE
     * RESULTADOS
     * EVOLUCION
     * CONTROL
     * AGENCIAS
     */
    @NotBlank(message = "Debe seleccionar un dashboard.")
    private String tipoDashboard;

    // =========================================================
    // PERÍODO CONTABLE
    // =========================================================

    @NotNull(message = "Debe seleccionar el año.")
    @Min(value = 2000, message = "El año no es válido.")
    @Max(value = 2100, message = "El año no es válido.")
    private Integer anio;

    @NotNull(message = "Debe seleccionar el mes.")
    @Min(value = 1, message = "El mes debe estar entre 1 y 12.")
    @Max(value = 12, message = "El mes debe estar entre 1 y 12.")
    private Integer mes;

    // =========================================================
    // AGENCIA
    // =========================================================

    /**
     * null: consulta consolidada de las agencias autorizadas.
     *
     * Con valor: consulta de una agencia específica.
     *
     * El servicio debe verificar que la agencia solicitada
     * esté autorizada para el usuario autenticado.
     *
     * No se debe confiar únicamente en el valor recibido
     * desde el frontend.
     */
    private Integer idAgencia;
}
