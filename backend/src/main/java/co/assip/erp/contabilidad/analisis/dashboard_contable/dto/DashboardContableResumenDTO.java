
package co.assip.erp.contabilidad.analisis.dashboard_contable.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DashboardContableResumenDTO {

    // =========================================================
    // SITUACIÓN FINANCIERA
    // =========================================================

    /**
     * Clase 1 - Activo.
     */
    private BigDecimal totalActivo = BigDecimal.ZERO;

    /**
     * Clase 2 - Pasivo.
     *
     * Se presenta como valor positivo para facilitar
     * la lectura de los indicadores financieros.
     */
    private BigDecimal totalPasivo = BigDecimal.ZERO;

    /**
     * Clase 3 - Patrimonio.
     *
     * Se presenta según su naturaleza contable,
     * incluyendo el efecto de los resultados
     * cuando corresponda.
     */
    private BigDecimal totalPatrimonio = BigDecimal.ZERO;

    // =========================================================
    // ESTADO DE RESULTADOS
    // =========================================================

    /**
     * Clase 4 - Ingresos.
     */
    private BigDecimal totalIngresos = BigDecimal.ZERO;

    /**
     * Clase 5 - Gastos.
     */
    private BigDecimal totalGastos = BigDecimal.ZERO;

    /**
     * Clase 6 - Costos.
     */
    private BigDecimal totalCostos = BigDecimal.ZERO;

    /**
     * Resultado del ejercicio:
     *
     * Ingresos - Gastos - Costos.
     *
     * Positivo: excedente.
     * Negativo: pérdida.
     */
    private BigDecimal resultadoEjercicio = BigDecimal.ZERO;

    // =========================================================
    // INDICADORES FINANCIEROS
    // =========================================================

    /**
     * Activo menos pasivo.
     *
     * Indicador de control patrimonial.
     */
    private BigDecimal activoMenosPasivo = BigDecimal.ZERO;

    /**
     * Diferencia entre activo, pasivo y patrimonio.
     *
     * Debe interpretarse considerando la presentación
     * contable del resultado del ejercicio.
     */
    private BigDecimal diferenciaPatrimonial = BigDecimal.ZERO;

    /**
     * Participación del pasivo sobre el activo.
     *
     * Se expresa como porcentaje.
     */
    private BigDecimal porcentajeEndeudamiento = BigDecimal.ZERO;

    /**
     * Participación del patrimonio sobre el activo.
     *
     * Se expresa como porcentaje.
     */
    private BigDecimal porcentajePatrimonio = BigDecimal.ZERO;

    /**
     * Resultado del ejercicio sobre ingresos.
     *
     * Se expresa como porcentaje.
     */
    private BigDecimal margenExcedente = BigDecimal.ZERO;

    // =========================================================
    // COMPARATIVOS
    // =========================================================

    /**
     * Resultado del período anterior comparable.
     */
    private BigDecimal resultadoPeriodoAnterior = BigDecimal.ZERO;

    /**
     * Variación absoluta del resultado.
     */
    private BigDecimal variacionResultado = BigDecimal.ZERO;

    /**
     * Variación porcentual respecto al período anterior.
     *
     * Puede ser null cuando la base de comparación
     * es cero o no existe información comparable.
     */
    private BigDecimal porcentajeVariacionResultado;

}
