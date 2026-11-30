
package co.assip.erp.contabilidad.analisis.dashboard_contable.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DashboardContableComposicionDTO {

    // =========================================================
    // IDENTIFICACIÓN CONTABLE
    // =========================================================

    /**
     * Código de la cuenta o agrupación contable.
     *
     * Ejemplos:
     * 1    - Activo
     * 11   - Disponible
     * 1105 - Caja
     */
    private String codigoCuenta;

    /**
     * Nombre de la cuenta según el catálogo contable.
     */
    private String nombreCuenta;

    /**
     * Clase contable a la que pertenece la cuenta.
     *
     * 1 - Activo
     * 2 - Pasivo
     * 3 - Patrimonio
     * 4 - Ingresos
     * 5 - Gastos
     * 6 - Costos
     */
    private String claseContable;

    /**
     * Nivel de agrupación de la cuenta.
     *
     * Se determina a partir de la estructura
     * real del catálogo contable.
     */
    private Integer nivelCuenta;

    /**
     * Código de la cuenta inmediatamente superior.
     *
     * Permite construir visualizaciones jerárquicas.
     */
    private String codigoCuentaPadre;

    // =========================================================
    // SALDOS CONTABLES
    // =========================================================

    /**
     * Saldo contable original, conservando su signo
     * según la naturaleza y la fuente consultada.
     */
    private BigDecimal saldoContable = BigDecimal.ZERO;

    /**
     * Saldo normalizado para presentación.
     *
     * El servicio aplica las reglas de naturaleza
     * débito/crédito de cada cuenta.
     */
    private BigDecimal saldoPresentacion = BigDecimal.ZERO;

    // =========================================================
    // PARTICIPACIÓN PORCENTUAL
    // =========================================================

    /**
     * Porcentaje de participación respecto al total
     * de la agrupación seleccionada.
     *
     * Ejemplo:
     * Disponible / Total Activo * 100.
     *
     * Puede ser null cuando no existe una base
     * válida para calcular la participación.
     */
    private BigDecimal porcentajeParticipacion;

    /**
     * Total de referencia utilizado para calcular
     * la participación porcentual.
     */
    private BigDecimal totalReferencia = BigDecimal.ZERO;

    // =========================================================
    // CONTROL DE AGRUPACIÓN
    // =========================================================

    /**
     * Indica si la cuenta tiene cuentas subordinadas.
     *
     * No significa que su saldo deba sumarse nuevamente
     * al saldo de sus cuentas hijas.
     */
    private Boolean tieneHijos;

    /**
     * Indica si el registro corresponde a una cuenta
     * agrupadora o a una cuenta de detalle.
     */
    private Boolean agrupadora;

    // =========================================================
    // INFORMACIÓN DE PRESENTACIÓN
    // =========================================================

    /**
     * Orden de presentación dentro del gráfico
     * o tabla de composición.
     */
    private Integer orden;

}
