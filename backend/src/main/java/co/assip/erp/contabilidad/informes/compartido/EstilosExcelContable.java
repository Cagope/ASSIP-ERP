package co.assip.erp.contabilidad.informes.compartido;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Workbook;

/** Estilos compartidos de los balances contables exportados a Excel. */
public final class EstilosExcelContable {

    private static final short VERDE = IndexedColors.DARK_GREEN.getIndex();

    private EstilosExcelContable() {
        // Clase utilitaria: no requiere instancias.
    }

    /** Conserva el estilo institucional existente de los balances. */
    public static CellStyle estilo(Workbook libro, boolean negrita, short tamano,
                                   Short fondo, boolean numerico) {
        CellStyle estilo = libro.createCellStyle();
        Font fuente = libro.createFont();
        fuente.setBold(negrita);
        fuente.setFontHeightInPoints(tamano);
        if (fondo != null && fondo == VERDE) fuente.setColor(IndexedColors.WHITE.getIndex());
        estilo.setFont(fuente);
        if (fondo != null) {
            estilo.setFillForegroundColor(fondo);
            estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        if (numerico) {
            estilo.setDataFormat(libro.createDataFormat().getFormat("#,##0.00;[Red](#,##0.00)"));
            estilo.setAlignment(HorizontalAlignment.RIGHT);
        }
        return estilo;
    }

    /**
     * Estilo compartido para PyG. Conserva las particularidades visuales
     * de cada informe, incluido el texto blanco opcional sobre fondo azul.
     * El formato se aplica a celdas numéricas, no transforma sus valores.
     */
    public static CellStyle estiloPyG(
            Workbook libro,
            boolean negrita,
            short tamano,
            Short fondo,
            String formato,
            boolean textoBlancoEnAzul
    ) {
        CellStyle estilo = libro.createCellStyle();
        Font fuente = libro.createFont();
        fuente.setFontName("Arial");
        fuente.setFontHeightInPoints(tamano);
        fuente.setBold(negrita);

        if (textoBlancoEnAzul
                && fondo != null
                && fondo == IndexedColors.DARK_BLUE.getIndex()) {
            fuente.setColor(IndexedColors.WHITE.getIndex());
        }

        estilo.setFont(fuente);
        estilo.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);

        if (fondo != null) {
            estilo.setFillForegroundColor(fondo);
            estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }

        if (formato != null) {
            estilo.setDataFormat(libro.createDataFormat().getFormat(formato));
            estilo.setAlignment(HorizontalAlignment.RIGHT);
        } else {
            estilo.setAlignment(HorizontalAlignment.LEFT);
        }
        return estilo;
    }
}
