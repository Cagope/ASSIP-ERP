package co.assip.erp.shared.pdf;

import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;

import java.awt.Color;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Utilidades de presentación PDF compartidas por los módulos de ASSIP ERP.
 * No contiene consultas, cálculos financieros ni reglas de negocio.
 *
 * Los métodos celda y agregarCelda conservan estilos distintos de los
 * informes originales: bordes completos y borde inferior, respectivamente.
 */
public final class AssipPdf {

    private static final Locale COLOMBIA = Locale.forLanguageTag("es-CO");

    private AssipPdf() {
    }

    /** Celda con bordes completos utilizada por balances de vigencias y estado de cuentas. */
    public static void celda(PdfPTable tabla, String texto, boolean negrita,
                             boolean numero, Font fuenteNormal, Font fuenteNegrita) {
        PdfPCell celda = new PdfPCell(new Phrase(texto == null ? "" : texto,
                negrita ? fuenteNegrita : fuenteNormal));
        celda.setPadding(4);
        celda.setHorizontalAlignment(numero ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        celda.setBorderColor(new Color(220, 225, 230));
        tabla.addCell(celda);
    }

    /** Celda con borde inferior utilizada por balance comparado y de comprobación. */
    public static void agregarCelda(PdfPTable tabla, String valor, Font fuente,
                                    Color fondo, int alineacion) {
        PdfPCell celda = new PdfPCell(new Phrase(valor, fuente));
        celda.setPadding(4);
        celda.setBackgroundColor(fondo);
        celda.setHorizontalAlignment(alineacion);
        celda.setBorder(Rectangle.BOTTOM);
        celda.setBorderColor(new Color(222, 229, 232));
        tabla.addCell(celda);
    }

    /**
     * Celda de texto con borde inferior configurable para libros oficiales.
     * Los parámetros preservan la tipografía y presentación propia de cada informe.
     */
    public static PdfPCell celdaBordeInferior(String texto, Font fuente, int alineacion,
                                              int padding, Color colorBorde,
                                              boolean centrarVerticalmente) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, fuente));
        celda.setHorizontalAlignment(alineacion);
        if (centrarVerticalmente) {
            celda.setVerticalAlignment(Element.ALIGN_MIDDLE);
        }
        celda.setPadding(padding);
        celda.setBorder(Rectangle.BOTTOM);
        celda.setBorderColor(colorBorde);
        return celda;
    }

    /** Formato de dinero original de balances de vigencias y estado de cuentas. */
    public static String dinero(BigDecimal valor) {
        return formatoDecimal().format(valor);
    }

    /** Formato de dinero original de balance comparado y de comprobación. */
    public static String moneda(BigDecimal valor) {
        return valor == null ? "—" : formatoDecimal().format(valor);
    }

    /** Formato de porcentaje original de balance comparado y de comprobación. */
    public static String porcentaje(BigDecimal valor) {
        return valor == null ? "N/A" : moneda(valor) + " %";
    }

    private static DecimalFormat formatoDecimal() {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(COLOMBIA);
        simbolos.setGroupingSeparator('.');
        simbolos.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.00;(#,##0.00)", simbolos);
    }

    /** Importe para informes que representan un valor nulo como cero. */
    public static String numeroCero(BigDecimal valor) {
        return formatoDecimal().format(valor == null ? BigDecimal.ZERO : valor);
    }

    /** Porcentaje que presenta los valores ausentes como N/D. */
    public static String porcentajeNoDisponible(BigDecimal valor) {
        return valor == null ? "N/D" : formatoDecimal().format(valor) + " %";
    }

    /** Extracto de Cartera: pesos enteros, prefijo $ y redondeo HALF_UP. */
    public static String pesosExtractoCartera(BigDecimal valor) {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(COLOMBIA);
        simbolos.setGroupingSeparator('.');
        simbolos.setDecimalSeparator(',');
        DecimalFormat formato = new DecimalFormat("$ #,##0", simbolos);
        formato.setRoundingMode(RoundingMode.HALF_UP);
        return formato.format(valor == null ? BigDecimal.ZERO : valor);
    }

    /** Expediente de Originación: decimales opcionales, hasta dos o cuatro. */
    public static String numeroOriginacion(BigDecimal numero, int decimales) {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(COLOMBIA);
        simbolos.setGroupingSeparator('.');
        simbolos.setDecimalSeparator(',');
        DecimalFormat formato = new DecimalFormat(
                decimales == 4 ? "#,##0.####" : "#,##0.##", simbolos);
        return formato.format(numero);
    }

    /** Extracto de Depósitos: conserva el patrón y símbolos del formato original. */
    public static String importeExtractoDepositos(BigDecimal valor) {
        return valor == null ? "0.00" : new DecimalFormat("#,##0.00").format(valor);
    }
    /** Tabla PDF con anchos relativos y ocupación total de la página. */
    public static PdfPTable tablaAnchos(float... anchos) throws com.lowagie.text.DocumentException {
        PdfPTable tabla = new PdfPTable(anchos);
        tabla.setWidthPercentage(100);
        return tabla;
    }

    /** Agrega una celda simple conservando los bordes y rellenos predeterminados de OpenPDF. */
    public static void celdaSimple(PdfPTable tabla, String texto, Font fuente) {
        tabla.addCell(new Phrase(texto == null ? "" : texto, fuente));
    }


    /** Celda con bordes predeterminados y alineación configurable. */
    public static void celdaAlineada(PdfPTable tabla, String texto, Font fuente,
                                    int alineacion, float relleno) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, fuente));
        celda.setPadding(relleno);
        celda.setHorizontalAlignment(alineacion);
        tabla.addCell(celda);
    }

    /** Celda con contenido y borde configurable para documentos de Seguridad. */
    public static PdfPCell celdaConBorde(Phrase contenido, float padding, Color colorBorde) {
        PdfPCell celda = new PdfPCell(contenido);
        celda.setPadding(padding);
        celda.setBorderColor(colorBorde);
        return celda;
    }

    /** Agrega dos celdas sin bordes para datos de etiqueta y valor. */
    public static void parSinBordes(PdfPTable tabla, String etiqueta, Object valor,
                                   Font fuenteEtiqueta, Font fuenteValor) {
        PdfPCell izquierda = new PdfPCell(new Phrase(etiqueta, fuenteEtiqueta));
        izquierda.setBorder(Rectangle.NO_BORDER);
        izquierda.setPadding(4);
        PdfPCell derecha = new PdfPCell(new Phrase(String.valueOf(valor), fuenteValor));
        derecha.setBorder(Rectangle.NO_BORDER);
        derecha.setPadding(4);
        tabla.addCell(izquierda);
        tabla.addCell(derecha);
    }
}
