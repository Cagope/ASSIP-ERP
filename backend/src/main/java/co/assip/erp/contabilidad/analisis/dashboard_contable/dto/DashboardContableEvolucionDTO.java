
package co.assip.erp.contabilidad.analisis.dashboard_contable.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DashboardContableEvolucionDTO {

    // =========================================================
    // IDENTIFICACIÓN DEL PERÍODO
    // =========================================================

    private Integer anio;

    private Integer mes;

    /**
     * Etiqueta para representar el período en los gráficos.
     * Ejemplo: ENE 2026.
     */
    private String periodo;

    /**
     * CERRADO: cifras definitivas.
     * PROVISIONAL: cifras del período abierto.
     * MIXTO: consolidado con distintos estados.
     */
    private String estadoPeriodo;

    private Boolean definitivo;

    // =========================================================
    // SITUACIÓN FINANCIERA
    // =========================================================

    /**
     * Saldos acumulados al cierre del período consultado.
     */
    private BigDecimal totalActivo = BigDecimal.ZERO;

    private BigDecimal totalPasivo = BigDecimal.ZERO;

    private BigDecimal totalPatrimonio = BigDecimal.ZERO;

    // =========================================================
    // ESTADO DE RESULTADOS
    // =========================================================

    /**
     * Valores acumulados del ejercicio hasta el mes
     * correspondiente.
     */
    private BigDecimal totalIngresos = BigDecimal.ZERO;

    private BigDecimal totalGastos = BigDecimal.ZERO;

    private BigDecimal totalCostos = BigDecimal.ZERO;

    /**
     * Excedente o pérdida acumulada del ejercicio.
     */
    private BigDecimal resultadoEjercicio = BigDecimal.ZERO;

    // =========================================================
    // MOVIMIENTO DEL MES
    // =========================================================

    /**
     * Ingresos correspondientes exclusivamente al mes.
     */
    private BigDecimal ingresosMes = BigDecimal.ZERO;

    /**
     * Gastos correspondientes exclusivamente al mes.
     */
    private BigDecimal gastosMes = BigDecimal.ZERO;

    /**
     * Costos correspondientes exclusivamente al mes.
     */
    private BigDecimal costosMes = BigDecimal.ZERO;

    /**
     * Excedente o pérdida del mes.
     */
    private BigDecimal resultadoMes = BigDecimal.ZERO;

    // =========================================================
    // INDICADORES FINANCIEROS
    // =========================================================

    /**
     * Pasivo / Activo * 100.
     *
     * Puede ser null si el activo es cero.
     */
    private BigDecimal porcentajeEndeudamiento;

    /**
     * Patrimonio / Activo * 100.
     *
     * Puede ser null si el activo es cero.
     */
    private BigDecimal porcentajePatrimonio;

    /**
     * Resultado acumulado / Ingresos acumulados * 100.
     *
     * Puede ser null si los ingresos son cero.
     */
    private BigDecimal margenExcedente;

    // =========================================================
    // CONTROL DE INFORMACIÓN
    // =========================================================

    /**
     * Número de agencias incluidas en el período.
     */
    private Integer cantidadAgencias;

    /**
     * Indica si la información del período está completa
     * para las agencias seleccionadas.
     */
    private Boolean informacionCompleta;

}
