package co.assip.erp.seguridad.informes.resumen_actividades;

import co.assip.erp.seguridad.informes.resumen_actividades.dto.ResumenActividadDTO;
import co.assip.erp.seguridad.informes.resumen_actividades.dto.DetalleActividadDTO;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.PdfPCell;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Comparator;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import static co.assip.erp.shared.pdf.AssipPdf.tablaAnchos;
import static co.assip.erp.shared.pdf.AssipPdf.celdaSimple;

@Service
public class ResumenActividadExportService {
    private static final String COOPERATIVA = "COOPERATIVA DE AHORRO Y CRÉDITO DEL VALLE DE SAN JOSÉ";
    private static final String[] COLUMNAS = {"USUARIO", "MÓDULO", "ACTIVIDAD", "CANTIDAD"};
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private String periodo(LocalDate desde, LocalDate hasta, List<ResumenActividadDTO> datos) {
        long total = datos.stream().mapToLong(ResumenActividadDTO::cantidad).sum();
        return "Período: " + desde.format(FECHA) + " a " + hasta.format(FECHA)
                + "  |  Actividades: " + total;
    }

    public byte[] excel(List<ResumenActividadDTO> datos, List<DetalleActividadDTO> detalle,
                        LocalDate desde, LocalDate hasta) {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            var hoja = libro.createSheet("Resumen");
            String[] titulos = {COOPERATIVA, "COOPVALLE", "RESUMEN DE ACTIVIDADES", periodo(desde, hasta, datos)};
            var negrita = libro.createCellStyle();
            var fuente = libro.createFont();
            fuente.setBold(true);
            negrita.setFont(fuente);
            for (int i = 0; i < titulos.length; i++) {
                var celda = hoja.createRow(i).createCell(0);
                celda.setCellValue(titulos[i]);
                if (i < 3) celda.setCellStyle(negrita);
            }
            var cabecera = hoja.createRow(5);
            for (int i = 0; i < COLUMNAS.length; i++) {
                var celda = cabecera.createCell(i);
                celda.setCellValue(COLUMNAS[i]);
                celda.setCellStyle(negrita);
            }
            var estiloCorte = libro.createCellStyle();
            estiloCorte.cloneStyleFrom(negrita);
            estiloCorte.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
            estiloCorte.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var estiloSubtotal = libro.createCellStyle();
            estiloSubtotal.cloneStyleFrom(negrita);
            estiloSubtotal.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            estiloSubtotal.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            int fila = 6;
            for (var grupo : agrupar(datos).entrySet()) {
                var corte = hoja.createRow(fila++);
                corte.createCell(0).setCellValue(grupo.getKey());
                for (int c = 0; c < 4; c++) {
                    if (c > 0) corte.createCell(c);
                    corte.getCell(c).setCellStyle(estiloCorte);
                }
                hoja.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(fila - 1, fila - 1, 0, 3));
                long subtotal = 0;
                for (var dato : grupo.getValue()) {
                    var r = hoja.createRow(fila++);
                    r.createCell(0).setCellValue("");
                    r.createCell(1).setCellValue(dato.modulo());
                    r.createCell(2).setCellValue(dato.accion());
                    r.createCell(3).setCellValue(dato.cantidad());
                    subtotal += dato.cantidad();
                }
                var r = hoja.createRow(fila++);
                r.createCell(0).setCellValue("SUBTOTAL — " + grupo.getKey());
                r.createCell(1).setCellValue("");
                r.createCell(2).setCellValue("");
                r.createCell(3).setCellValue(subtotal);
                for (int c = 0; c < 4; c++) r.getCell(c).setCellStyle(estiloSubtotal);
            }
            var totales = hoja.createRow(fila);
            totales.createCell(0).setCellValue("TOTAL DE ACTIVIDADES");
            totales.createCell(3).setCellValue(datos.stream().mapToLong(ResumenActividadDTO::cantidad).sum());
            totales.getCell(0).setCellStyle(negrita);
            totales.getCell(3).setCellStyle(negrita);
            hoja.createFreezePane(0, 6);
            int[] anchos = {48, 22, 35, 18};
            for (int i = 0; i < anchos.length; i++) hoja.setColumnWidth(i, anchos[i] * 256);
            // Segunda hoja: una fila por actividad, agrupada visualmente por usuario.
            var hojaDetalle = libro.createSheet("Detalle por usuario");
            String[] titulosDetalle = {
                    COOPERATIVA,
                    "COOPVALLE",
                    "DETALLE DE ACTIVIDADES POR USUARIO",
                    periodo(desde, hasta, datos)
            };
            for (int i = 0; i < titulosDetalle.length; i++) {
                var celda = hojaDetalle.createRow(i).createCell(0);
                celda.setCellValue(titulosDetalle[i]);
                if (i < 3) celda.setCellStyle(negrita);
            }
            String[] columnasDetalle = {"FECHA Y HORA", "USUARIO", "MÓDULO", "ACTIVIDAD", "DESCRIPCIÓN", "RESULTADO", "IP ORIGEN"};
            var cabeceraDetalle = hojaDetalle.createRow(5);
            for (int i = 0; i < columnasDetalle.length; i++) {
                var celda = cabeceraDetalle.createCell(i);
                celda.setCellValue(columnasDetalle[i]);
                celda.setCellStyle(negrita);
            }
            var estiloFecha = libro.createCellStyle();
            estiloFecha.setDataFormat(libro.getCreationHelper().createDataFormat()
                    .getFormat("dd/mm/yyyy hh:mm:ss"));
            int filaDetalle = 6;
            var gruposDetalle = new LinkedHashMap<String, List<DetalleActividadDTO>>();
            for (var actividad : detalle) {
                gruposDetalle.computeIfAbsent(actividad.usuario(), k -> new ArrayList<>()).add(actividad);
            }
            for (var grupo : gruposDetalle.entrySet()) {
                var corte = hojaDetalle.createRow(filaDetalle++);
                corte.createCell(0).setCellValue(grupo.getKey());
                for (int c = 0; c < 7; c++) {
                    if (c > 0) corte.createCell(c);
                    corte.getCell(c).setCellStyle(estiloCorte);
                }
                hojaDetalle.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(
                        filaDetalle - 1, filaDetalle - 1, 0, 6));
                for (var actividad : grupo.getValue()) {
                    var r = hojaDetalle.createRow(filaDetalle++);
                    var fecha = r.createCell(0);
                    fecha.setCellValue(actividad.fechaHora());
                    fecha.setCellStyle(estiloFecha);
                    r.createCell(1).setCellValue(actividad.usuario());
                    r.createCell(2).setCellValue(actividad.modulo());
                    r.createCell(3).setCellValue(actividad.accion());
                    r.createCell(4).setCellValue(actividad.descripcion());
                    r.createCell(5).setCellValue(actividad.resultado() == null ? "NO DISPONIBLE" : actividad.resultado());
                    r.createCell(6).setCellValue(actividad.ipOrigen() == null ? "NO DISPONIBLE" : actividad.ipOrigen());
                }
                var r = hojaDetalle.createRow(filaDetalle++);
                r.createCell(0).setCellValue("SUBTOTAL DE ACTIVIDADES: " + grupo.getValue().size());
                for (int c = 0; c < 7; c++) {
                    if (c > 0) r.createCell(c);
                    r.getCell(c).setCellStyle(estiloSubtotal);
                }
                hojaDetalle.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(
                        filaDetalle - 1, filaDetalle - 1, 0, 6));
            }
            hojaDetalle.createFreezePane(0, 6);
            int[] anchosDetalle = {23, 52, 22, 32, 95, 19, 23};
            for (int i = 0; i < anchosDetalle.length; i++) {
                hojaDetalle.setColumnWidth(i, anchosDetalle[i] * 256);
            }
            libro.write(salida);
            return salida.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Error al generar Excel de resumen", e);
        }
    }

    /** Mantiene juntas las actividades de cada funcionario en los tres formatos. */
    private Map<String, List<ResumenActividadDTO>> agrupar(List<ResumenActividadDTO> datos) {
        var grupos = new LinkedHashMap<String, List<ResumenActividadDTO>>();
        datos.stream()
                .sorted(Comparator.comparing(ResumenActividadDTO::usuario)
                        .thenComparing(Comparator.comparingLong(ResumenActividadDTO::cantidad).reversed()))
                .forEach(dato -> grupos.computeIfAbsent(dato.usuario(), k -> new ArrayList<>()).add(dato));
        return grupos;
    }

    public byte[] pdf(List<ResumenActividadDTO> datos, LocalDate desde, LocalDate hasta) {
        try (var salida = new ByteArrayOutputStream()) {
            var documento = new Document(PageSize.A4, 28, 28, 35, 35);
            PdfWriter.getInstance(documento, salida);
            documento.open();
            documento.add(new Paragraph(COOPERATIVA, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
            documento.add(new Paragraph("COOPVALLE", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10)));
            documento.add(new Paragraph("RESUMEN DE ACTIVIDADES", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14)));
            documento.add(new Paragraph(periodo(desde, hasta, datos)));
            documento.add(new Paragraph(" "));
            var tabla = tablaAnchos(48, 19, 26, 12);
            tabla.setHeaderRows(1);
            for (String columna : COLUMNAS) celdaSimple(tabla, columna, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9));
            for (var grupo : agrupar(datos).entrySet()) {
                var celdaGrupo = new PdfPCell(new Phrase(grupo.getKey(),
                        FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9)));
                celdaGrupo.setColspan(4);
                celdaGrupo.setPadding(7);
                celdaGrupo.setBackgroundColor(new java.awt.Color(234, 243, 238));
                tabla.addCell(celdaGrupo);
                long subtotal = 0;
                for (var dato : grupo.getValue()) {
                    celdaSimple(tabla, "", FontFactory.getFont(FontFactory.HELVETICA, 8));
                    celdaSimple(tabla, dato.modulo(), FontFactory.getFont(FontFactory.HELVETICA, 8));
                    celdaSimple(tabla, dato.accion(), FontFactory.getFont(FontFactory.HELVETICA, 8));
                    celdaSimple(tabla, String.valueOf(dato.cantidad()), FontFactory.getFont(FontFactory.HELVETICA, 8));
                    subtotal += dato.cantidad();
                }
                var celdaSubtotal = new PdfPCell(new Phrase("SUBTOTAL — " + grupo.getKey(),
                        FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8)));
                celdaSubtotal.setColspan(3);
                celdaSubtotal.setPadding(6);
                celdaSubtotal.setBackgroundColor(new java.awt.Color(241, 245, 249));
                tabla.addCell(celdaSubtotal);
                var totalGrupo = new PdfPCell(new Phrase(String.valueOf(subtotal),
                        FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8)));
                totalGrupo.setPadding(6);
                totalGrupo.setBackgroundColor(new java.awt.Color(241, 245, 249));
                tabla.addCell(totalGrupo);
            }
            celdaSimple(tabla, "TOTAL DE ACTIVIDADES", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8));
            celdaSimple(tabla, "", FontFactory.getFont(FontFactory.HELVETICA, 8));
            celdaSimple(tabla, "", FontFactory.getFont(FontFactory.HELVETICA, 8));
            celdaSimple(tabla, String.valueOf(datos.stream().mapToLong(ResumenActividadDTO::cantidad).sum()),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8));
            documento.add(tabla);
            documento.close();
            return salida.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Error al generar PDF de resumen", e);
        }
    }
}
