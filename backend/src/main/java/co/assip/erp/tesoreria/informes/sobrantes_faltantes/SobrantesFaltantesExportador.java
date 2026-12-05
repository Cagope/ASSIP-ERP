package co.assip.erp.tesoreria.informes.sobrantes_faltantes;

import co.assip.erp.tesoreria.informes.sobrantes_faltantes.dto.*;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import com.lowagie.text.Document;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

public final class SobrantesFaltantesExportador {
    private SobrantesFaltantesExportador() {}

    private static final String[] CAMPOS = {
        "fecha_contable", "codigo_agencia", "nombre_agencia", "codigo_caja", "nombre_caja",
        "documento_cajero", "nombre_cajero", "tipo_comprobante", "numero_comprobante",
        "concepto", "sobrante", "faltante", "estado", "usuario_registro",
        "funcionario_registro", "fecha_registro"
    };
    private static final String[] TITULOS = {
        "Fecha contable", "Agencia", "Nombre agencia", "Caja", "Nombre caja",
        "Documento cajero", "Cajero", "Tipo comprobante", "Número comprobante",
        "Concepto", "Sobrante", "Faltante", "Estado", "Usuario", "Funcionario", "Fecha registro"
    };

    public static byte[] excel(InformeDTO r, FiltrosDTO f) throws Exception {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            var hoja = libro.createSheet("Sobrantes y faltantes");
            hoja.createRow(0).createCell(0).setCellValue("COOPVALLE - SOBRANTES Y FALTANTES DE CAJA");
            hoja.createRow(1).createCell(0).setCellValue(f.fechaInicial() + " a " + f.fechaFinal());
            var encabezado = hoja.createRow(2);
            var estilo = libro.createCellStyle();
            var fuente = libro.createFont();
            fuente.setBold(true);
            estilo.setFont(fuente);
            var moneda = libro.createCellStyle();
            moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            for (int i = 0; i < TITULOS.length; i++) {
                var celda = encabezado.createCell(i);
                celda.setCellValue(TITULOS[i]);
                celda.setCellStyle(estilo);
                hoja.setColumnWidth(i, (i == 9 ? 65 : 23) * 256);
            }
            int n = 3;
            for (var fila : r.filas()) {
                var row = hoja.createRow(n++);
                for (int i = 0; i < CAMPOS.length; i++) {
                    var celda = row.createCell(i);
                    Object valor = fila.get(CAMPOS[i]);
                    if (valor instanceof Number numero) {
                        celda.setCellValue(numero.doubleValue());
                        celda.setCellStyle(moneda);
                    } else {
                        celda.setCellValue(valor == null ? "" : valor.toString());
                    }
                }
            }
            var total = hoja.createRow(n);
            total.createCell(0).setCellValue("TOTALES");
            total.createCell(10).setCellValue(r.sobrantes().doubleValue());
            total.createCell(11).setCellValue(r.faltantes().doubleValue());
            total.getCell(10).setCellStyle(moneda);
            total.getCell(11).setCellStyle(moneda);
            hoja.createFreezePane(0, 3);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    public static byte[] pdf(InformeDTO r, FiltrosDTO f) throws Exception {
        var salida = new ByteArrayOutputStream();
        var documento = new Document(PageSize.A3.rotate(), 24, 24, 24, 24);
        PdfWriter.getInstance(documento, salida);
        documento.open();
        documento.add(new Paragraph("COOPVALLE - SOBRANTES Y FALTANTES DE CAJA"));
        documento.add(new Paragraph(f.fechaInicial() + " a " + f.fechaFinal()));
        var tabla = new PdfPTable(CAMPOS.length);
        tabla.setWidthPercentage(100);
        tabla.setWidths(new float[]{2,1,3,1,2,2,3,1,2,5,2,2,2,2,3,3});
        var fuente = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 8);
        for (String titulo : TITULOS) {
            tabla.addCell(new com.lowagie.text.Phrase(titulo, fuente));
        }
        tabla.setHeaderRows(1);
        for (Map<String, Object> fila : r.filas()) {
            for (String campo : CAMPOS) {
                Object valor = fila.get(campo);
                tabla.addCell(new com.lowagie.text.Phrase(valor == null ? "" : valor.toString(), fuente));
            }
        }
        documento.add(tabla);
        documento.add(new Paragraph("Sobrantes: " + r.sobrantes() + " | Faltantes: "
                + r.faltantes() + " | Diferencia: " + r.diferencia()));
        documento.close();
        return salida.toByteArray();
    }
}
