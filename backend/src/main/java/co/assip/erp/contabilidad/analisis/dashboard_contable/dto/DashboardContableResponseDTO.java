
package co.assip.erp.contabilidad.analisis.dashboard_contable.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DashboardContableResponseDTO {

    // =========================================================
    // IDENTIFICACIÓN DEL DASHBOARD
    // =========================================================

    private String tipoDashboard;

    private String nombreDashboard;

    // =========================================================
    // PERÍODO CONSULTADO
    // =========================================================

    private Integer anio;

    private Integer mes;

    private String fechaCorte;

    /**
     * CERRADO:
     * Información definitiva del cierre mensual.
     *
     * PROVISIONAL:
     * Información calculada para un período abierto.
     *
     * MIXTO:
     * Consolidado con agencias en diferentes estados.
     */
    private String estadoPeriodo;

    private Boolean definitivo;

    // =========================================================
    // AGENCIA Y CONSOLIDACIÓN
    // =========================================================

    /**
     * null cuando se consulta un consolidado.
     */
    private Integer idAgencia;

    private String codigoAgencia;

    private String nombreAgencia;

    private Boolean consolidado;

    private Integer cantidadAgencias;

    // =========================================================
    // INDICADORES PRINCIPALES
    // =========================================================

    private DashboardContableResumenDTO resumen;

    // =========================================================
    // EVOLUCIÓN FINANCIERA
    // =========================================================

    private List<DashboardContableEvolucionDTO> evolucion =
            new ArrayList<>();

    // =========================================================
    // COMPOSICIÓN CONTABLE
    // =========================================================

    private List<DashboardContableComposicionDTO> composicion =
            new ArrayList<>();

    // =========================================================
    // COMPARATIVO POR AGENCIA
    // =========================================================

    private List<DashboardContableAgenciaDTO> agencias =
            new ArrayList<>();

    // =========================================================
    // CONTROL DE CIERRES CONTABLES
    // =========================================================

    private List<DashboardContableControlDTO> controles =
            new ArrayList<>();

    // =========================================================
    // INFORMACIÓN COMPLEMENTARIA
    // =========================================================

    private List<IndicadorDTO> indicadores =
            new ArrayList<>();

    private List<String> observaciones =
            new ArrayList<>();

    // =========================================================
    // INDICADORES GENÉRICOS
    // =========================================================

    @Getter
    @Setter
    public static class IndicadorDTO {

        private String codigo;

        private String nombre;

        private BigDecimal valor;

        private String unidad;

        private BigDecimal variacionAbsoluta;

        private BigDecimal variacionPorcentual;
    }
}
