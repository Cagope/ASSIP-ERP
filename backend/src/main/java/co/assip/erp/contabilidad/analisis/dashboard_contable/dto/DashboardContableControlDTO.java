
package co.assip.erp.contabilidad.analisis.dashboard_contable.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DashboardContableControlDTO {

    // =========================================================
    // IDENTIFICACIÓN DE LA AGENCIA
    // =========================================================

    /**
     * Identificador interno de la agencia.
     * Se obtiene desde el backend.
     */
    private Integer idAgencia;

    private String codigoAgencia;

    private String nombreAgencia;

    // =========================================================
    // IDENTIFICACIÓN DEL PERÍODO
    // =========================================================

    private Integer anio;

    private Integer mes;

    /**
     * Fecha específica del cierre diario.
     *
     * null cuando el registro corresponde
     * al control mensual.
     */
    private LocalDate fecha;

    /**
     * DIARIO o MENSUAL.
     */
    private String tipoControl;

    // =========================================================
    // ESTADO DEL PERÍODO
    // =========================================================

    /**
     * A: Abierto.
     * C: Cerrado.
     *
     * Se conserva el estado registrado
     * en las tablas contables.
     */
    private String estado;

    /**
     * Indica si el período está cerrado.
     */
    private Boolean cerrado;

    /**
     * Fecha en la que se realizó el cierre,
     * cuando esté disponible.
     */
    private LocalDate fechaCierre;

    // =========================================================
    // COMPROBANTES Y MOVIMIENTOS
    // =========================================================

    /**
     * Cantidad de comprobantes asociados
     * al período consultado.
     */
    private Long cantidadComprobantes = 0L;

    /**
     * Cantidad de movimientos contables
     * correspondientes al período.
     */
    private Long cantidadMovimientos = 0L;

    // =========================================================
    // TOTALES CONTABLES
    // =========================================================

    /**
     * Total de movimientos débito.
     */
    private BigDecimal totalDebitos = BigDecimal.ZERO;

    /**
     * Total de movimientos crédito.
     */
    private BigDecimal totalCreditos = BigDecimal.ZERO;

    /**
     * Diferencia contable:
     *
     * totalDebitos - totalCreditos.
     *
     * No debe ocultarse ni ajustarse
     * automáticamente.
     */
    private BigDecimal diferencia = BigDecimal.ZERO;

    // =========================================================
    // CONTROL DE CIERRES DIARIOS
    // =========================================================

    /**
     * Número de días del período que deben
     * considerarse para el control de cierres.
     */
    private Integer cantidadDiasPeriodo;

    /**
     * Días con cierre contable registrado.
     */
    private Integer diasCerrados;

    /**
     * Días pendientes de cierre.
     */
    private Integer diasPendientes;

    /**
     * Porcentaje de avance de cierres diarios.
     *
     * diasCerrados / cantidadDiasPeriodo * 100.
     */
    private BigDecimal porcentajeCierre;

    // =========================================================
    // VALIDACIÓN DE INFORMACIÓN
    // =========================================================

    /**
     * Indica si existen saldos contables
     * disponibles para el período.
     */
    private Boolean tieneSaldos;

    /**
     * Indica si se identificaron diferencias
     * contables.
     *
     * null cuando no existen datos suficientes
     * para determinarlo.
     */
    private Boolean tieneDiferencias;

    /**
     * Indica si la información del período
     * está completa para el control solicitado.
     */
    private Boolean informacionCompleta;

    // =========================================================
    // OBSERVACIONES
    // =========================================================

    /**
     * Advertencias sobre cierres pendientes,
     * saldos inexistentes o diferencias.
     */
    private String observacion;
}
