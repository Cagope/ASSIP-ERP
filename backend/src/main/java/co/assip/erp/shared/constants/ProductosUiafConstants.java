package co.assip.erp.shared.constants;

import java.util.Map;

/**
 * Códigos de producto definidos para el reporte PMSO de la UIAF.
 *
 * Las equivalencias de origen conservan la clasificación que utiliza el
 * procedimiento histórico del VB6 mientras se mantiene centralizada su
 * definición para evitar códigos dispersos en los repositorios.
 */
public final class ProductosUiafConstants {

    private ProductosUiafConstants() {
    }

    // Captaciones.
    public static final String CUENTA_AHORRO = "01";
    public static final String CUENTA_CORRIENTE = "02";
    public static final String CDAT = "05";
    public static final String OTRAS_CAPTACIONES = "07";
    public static final String AHORRO_CONTRACTUAL = "67";
    public static final String AHORRO_PERMANENTE = "68";
    public static final String BONOS = "69";
    public static final String APORTES_SOCIALES = "70";

    // Colocaciones.
    public static final String CREDITO_CONSUMO = "08";
    public static final String CREDITO_COMERCIAL = "09";
    public static final String CREDITO_VIVIENDA = "10";
    public static final String MICROCREDITO = "11";
    public static final String TARJETA_CREDITO = "12";
    public static final String TARJETA_PREPAGO = "13";
    public static final String FACTORING = "15";
    public static final String OTRAS_COLOCACIONES = "17";

    /**
     * Equivalencias históricas de depositos.formas_ahorro.codigo_forma
     * utilizadas por proceso_extraer_muestra_depos_uiafproduc_2026 del VB6.
     */
    private static final Map<String, String> FORMAS_AHORRO = Map.of(
            "01", APORTES_SOCIALES,
            "02", CUENTA_AHORRO,
            "03", CUENTA_AHORRO,
            "04", CUENTA_AHORRO,
            "05", CUENTA_AHORRO,
            "06", CUENTA_AHORRO,
            "07", AHORRO_CONTRACTUAL
    );

    /**
     * Equivalencias de cartera.codigo_clasificacion_credito conservadas
     * del procedimiento proceso_extraer_muestra_cartera_uiafproduc_por_mes
     * del VB6. En particular, Productivo (P) se conserva como código 11
     * porque esa es la regla histórica del reporte anterior.
     */
    private static final Map<String, String> CLASIFICACIONES_CARTERA = Map.of(
            "S", CREDITO_CONSUMO,
            "C", CREDITO_COMERCIAL,
            "M", MICROCREDITO,
            "P", MICROCREDITO
    );

    public static String codigoProductoDepositos(String codigoForma) {
        return buscarEquivalencia(
                FORMAS_AHORRO,
                codigoForma,
                "forma de ahorro"
        );
    }

    public static String codigoProductoCartera(String codigoClasificacion) {
        return buscarEquivalencia(
                CLASIFICACIONES_CARTERA,
                codigoClasificacion,
                "clasificación de cartera"
        );
    }

    private static String buscarEquivalencia(
            Map<String, String> equivalencias,
            String codigoOrigen,
            String descripcion
    ) {
        String codigo = codigoOrigen == null ? null : codigoOrigen.trim().toUpperCase();
        String resultado = equivalencias.get(codigo);

        if (resultado == null) {
            throw new IllegalArgumentException(
                    "No existe equivalencia UIAF para la " + descripcion + ": " + codigoOrigen
            );
        }

        return resultado;
    }
}
