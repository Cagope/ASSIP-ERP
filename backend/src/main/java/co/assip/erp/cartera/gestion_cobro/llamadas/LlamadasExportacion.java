package co.assip.erp.cartera.gestion_cobro.llamadas;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.text.NumberFormat;
import java.util.Locale;

/** Listados de trabajo: no registran gestiones. */
public final class LlamadasExportacion {
    private LlamadasExportacion() { }

    private static final String[] TITULOS = {
        "Agencia", "Línea", "Pagaré", "Documento", "Asociado", "Teléfonos",
        "Mora", "Saldo", "Capital est.", "Interés est.", "Subtotal est."
    };
    private static final String[] CAMPOS = {
        "codigo_agencia", "nombre_linea_credito", "pagare", "documento", "asociado", "telefonos",
        "dias_mora", "saldo_actual", "capital_vencido", "interes_corriente_estimado", "subtotal_estimado"
    };

    private static String texto(Map<String, Object> fila, String campo) {
        if ("telefonos".equals(campo)) {
            return java.util.stream.Stream.of("telefono", "celular_uno", "celular_dos")
                    .map(k -> Objects.toString(fila.get(k), "")).filter(v -> !v.isBlank())
                    .distinct().collect(java.util.stream.Collectors.joining(" / "));
        }
        return Objects.toString(fila.get(campo), "");
    }

    public static byte[] pdf(String encabezado, List<Map<String, Object>> filas) throws Exception {
        var salida = new ByteArrayOutputStream();
        var documento = new Document(PageSize.A4.rotate(), 24, 24, 28, 28);
        var escritor = PdfWriter.getInstance(documento, salida);
        escritor.setPageEvent(new PdfPageEventHelper() {
            @Override
            public void onEndPage(PdfWriter writer, Document doc) {
                ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                        new Phrase("Página " + writer.getPageNumber(), new Font(Font.HELVETICA, 8)),
                        doc.right(), 15, 0);
            }
        });
        documento.open();
        documento.add(new Paragraph("COOPVALLE - LISTADO DE LLAMADAS", new Font(Font.HELVETICA, 14, Font.BOLD)));
        documento.add(new Paragraph(encabezado, new Font(Font.HELVETICA, 10)));
        documento.add(new Paragraph("Créditos: " + filas.size() + " | Valores estimados; no constituyen liquidación.", new Font(Font.HELVETICA, 9)));
        var tabla = new PdfPTable(new float[]{5, 12, 8, 10, 20, 17, 5, 12, 11, 11, 11});
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(10);
        tabla.setHeaderRows(1);
        tabla.setSplitRows(false);
        for (String titulo : TITULOS) {
            var celda = new PdfPCell(new Phrase(titulo, new Font(Font.HELVETICA, 8, Font.BOLD)));
            celda.setBackgroundColor(new java.awt.Color(225, 232, 239));
            celda.setPadding(4);
            tabla.addCell(celda);
        }
        var moneda = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));
        moneda.setMinimumFractionDigits(2);
        moneda.setMaximumFractionDigits(2);
        for (var fila : filas) {
            // Una fila exterior indivisible contiene el crédito y sus observaciones.
            var bloque = new PdfPTable(new float[]{5, 12, 8, 10, 20, 17, 5, 12, 11, 11, 11});
            bloque.setWidthPercentage(100);
            for (int i = 0; i < CAMPOS.length; i++) {
                Object valor = fila.get(CAMPOS[i]);
                String contenido = i >= 7 && valor instanceof Number ? moneda.format(valor) : texto(fila, CAMPOS[i]);
                var celda = new PdfPCell(new Phrase(contenido, new Font(Font.HELVETICA, 8)));
                celda.setPadding(4);
                if (i >= 7) celda.setHorizontalAlignment(Element.ALIGN_RIGHT);
                bloque.addCell(celda);
            }
            // Tres renglones para diligenciar las observaciones a mano.
            var textoObservaciones = new Phrase(16f,
                    "Observaciones: __________________________________________________________________________________________\n"
                    + "________________________________________________________________________________________________________\n"
                    + "________________________________________________________________________________________________________\n"
                    + "Fecha llamada: ______________   Fecha compromiso: ______________   Valor: __________________",
                    new Font(Font.HELVETICA, 9));
            var observacion = new PdfPCell(textoObservaciones);
            observacion.setLeading(16f, 0f);
            observacion.setColspan(CAMPOS.length);
            observacion.setPadding(7);
            bloque.addCell(observacion);

            var contenedor = new PdfPCell(bloque);
            contenedor.setColspan(CAMPOS.length);
            contenedor.setBorder(Rectangle.NO_BORDER);
            contenedor.setPadding(0);
            tabla.addCell(contenedor);
        }
        documento.add(tabla);
        documento.close();
        return salida.toByteArray();
    }

    public static byte[] excel(String encabezado, List<Map<String, Object>> filas) throws Exception {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            var hoja = libro.createSheet("Llamadas");
            hoja.createRow(0).createCell(0).setCellValue("COOPVALLE - " + encabezado);
            hoja.createRow(1).createCell(0).setCellValue("Valores estimados; no constituyen liquidación.");
            var cabecera = hoja.createRow(2);
            var estilo = libro.createCellStyle();
            var fuente = libro.createFont();
            fuente.setBold(true);
            estilo.setFont(fuente);
            var moneda = libro.createCellStyle();
            moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            String[] adicionales = {"Fecha llamada", "Resultado", "Observaciones", "Fecha compromiso", "Valor compromiso"};
            for (int i = 0; i < TITULOS.length + adicionales.length; i++) {
                var celda = cabecera.createCell(i);
                celda.setCellValue(i < TITULOS.length ? TITULOS[i] : adicionales[i - TITULOS.length]);
                celda.setCellStyle(estilo);
                hoja.setColumnWidth(i, (i == 4 || i == 5 || i == 13 ? 40 : 19) * 256);
            }
            int numero = 3;
            for (var fila : filas) {
                var renglon = hoja.createRow(numero++);
                for (int i = 0; i < CAMPOS.length; i++) {
                    var celda = renglon.createCell(i);
                    Object valor = fila.get(CAMPOS[i]);
                    if (i >= 6 && valor instanceof Number n) {
                        celda.setCellValue(n.doubleValue());
                        if (i >= 7) celda.setCellStyle(moneda);
                    } else {
                        celda.setCellValue(texto(fila, CAMPOS[i]));
                    }
                }
                for (int i = CAMPOS.length; i < CAMPOS.length + adicionales.length; i++) {
                    renglon.createCell(i);
                }
            }
            hoja.createFreezePane(0, 3);
            hoja.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(2, Math.max(2, numero - 1), 0, 15));
            libro.write(salida);
            return salida.toByteArray();
        }
    }
}
