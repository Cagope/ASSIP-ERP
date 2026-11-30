
package co.assip.erp.contabilidad.analisis.dashboard_contable.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DashboardContableAgenciaDTO {

    // =========================================================
    // IDENTIFICACIÓN DE LA AGENCIA
    // =========================================================

    /**
     * Identificador interno de la agencia.
     *
     * Se obtiene desde el backend.
     * El funcionario no debe digitarlo.
     */
    private Integer idAgencia;

    /**
     * Código institucional de la agencia.
     */
    private String codigoAgencia;

    /**
     * Nombre de la agencia.
     */
    private String nombreAgencia;

    // =========================================================
    // PERÍODO CONTABLE
    // =========================================================

    private Integer anio;

    private Integer mes;

    /**
     * Fecha de corte en formato ISO: yyyy-MM-dd.
     */
    private String fechaCorte;

    /**
     * CERRADO:
     * Cifras definitivas del cierre mensual.
     *
     * PROVISIONAL:
     * Cifras calculadas para un período abierto.
     *
     * SIN_INFORMACION:
     * No existen datos suficientes para presentar
     * los indicadores de la agencia.
     */
    private String estadoPeriodo;

    private Boolean definitivo;

    /**
     * Indica si existen datos suficientes para
     * calcular los indicadores del período.
     */
    private Boolean informacionCompleta;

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
     * Saldo normalizado para presentación.
     */
    private BigDecimal totalPasivo = BigDecimal.ZERO;

    /**
     * Clase 3 - Patrimonio.
     *
     * Saldo normalizado para presentación.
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
     * Resultado acumulado del ejercicio:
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
     * Pasivo / Activo * 100.
     *
     * null cuando el activo es cero o no existe
     * información suficiente.
     */
    private BigDecimal porcentajeEndeudamiento;

    /**
     * Patrimonio / Activo * 100.
     */
    private BigDecimal porcentajePatrimonio;

    /**
     * Resultado del ejercicio / Ingresos * 100.
     */
    private BigDecimal margenExcedente;

    // =========================================================
    // PARTICIPACIÓN EN EL CONSOLIDADO
    // =========================================================

    /**
     * Participación del activo de la agencia
     * sobre el activo consolidado autorizado.
     */
    private BigDecimal participacionActivo;

    /**
     * Participación de los ingresos de la agencia
     * sobre los ingresos consolidados autorizados.
     */
    private BigDecimal participacionIngresos;

    /**
     * Participación del resultado de la agencia
     * sobre el resultado consolidado.
     *
     * Puede ser null si el consolidado es cero.
     */
    private BigDecimal participacionResultado;

    // =========================================================
    // CONTROL CONTABLE
    // =========================================================

    /**
     * Diferencia de comprobación contable detectada
     * para la agencia y el período.
     *
     * No debe asumirse cero cuando la información
     * de origen esté incompleta.
     */
    private BigDecimal diferenciaContable;

    /**
     * Observación sobre cierres, saldos faltantes
     * o inconsistencias detectadas.
     */
    private String observacion;
}
