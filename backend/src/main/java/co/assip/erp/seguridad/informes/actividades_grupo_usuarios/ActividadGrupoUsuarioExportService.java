package co.assip.erp.seguridad.informes.actividades_grupo_usuarios;

import co.assip.erp.seguridad.informes.actividades_grupo_usuarios.dto.ActividadGrupoUsuarioDTO;
import com.lowagie.text.*;
import static co.assip.erp.shared.pdf.AssipPdf.tablaAnchos;
import static co.assip.erp.shared.pdf.AssipPdf.celdaSimple;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ActividadGrupoUsuarioExportService {
    private static final String COOPERATIVA = "COOPERATIVA DE AHORRO Y CRÉDITO DEL VALLE DE SAN JOSÉ";
    private static final String SIGLA = "COOPVALLE";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final String[] COLUMNAS = {"FECHA Y HORA", "USUARIO", "MÓDULO", "ACTIVIDAD", "DESCRIPCIÓN", "RESULTADO", "IP ORIGEN"};

    public byte[] excel(List<ActividadGrupoUsuarioDTO> datos, LocalDate desde, LocalDate hasta) {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            var hoja = libro.createSheet("Actividades");
            var filaCooperativa = hoja.createRow(0);
            filaCooperativa.createCell(0).setCellValue(COOPERATIVA);
            var filaSigla = hoja.createRow(1);
            filaSigla.createCell(0).setCellValue(SIGLA);
            var filaTitulo = hoja.createRow(2);
            filaTitulo.createCell(0).setCellValue("ACTIVIDADES POR GRUPO DE USUARIOS");
            var filaPeriodo = hoja.createRow(3);
            filaPeriodo.createCell(0).setCellValue("Período: " + desde + " a " + hasta + "  |  Registros: " + datos.size());
            var estilo = libro.createCellStyle();
            var fuente = libro.createFont();
            fuente.setBold(true);
            estilo.setFont(fuente);
            for (int n = 0; n <= 2; n++) hoja.getRow(n).getCell(0).setCellStyle(estilo);
            var encabezado = hoja.createRow(5);
            for (int c = 0; c < COLUMNAS.length; c++) {
                var celda = encabezado.createCell(c);
                celda.setCellValue(COLUMNAS[c]);
                celda.setCellStyle(estilo);
            }
            int fila = 6;
            for (var a : datos) {
                var r = hoja.createRow(fila++);
                String[] valores = {a.fechaHora().format(FECHA), a.usuario(), a.modulo(), a.accion(), a.descripcion(),
                        a.resultado() == null ? "NO DISPONIBLE" : a.resultado(),
                        a.ipOrigen() == null ? "NO DISPONIBLE" : a.ipOrigen()};
                for (int c = 0; c < valores.length; c++) r.createCell(c).setCellValue(valores[c]);
            }
            hoja.createFreezePane(0, 6);
            hoja.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(5, Math.max(5, fila - 1), 0, 6));
            int[] anchos = {23, 23, 22, 28, 85, 19, 23};
            for (int c = 0; c < anchos.length; c++) hoja.setColumnWidth(c, anchos[c] * 256);
            libro.write(salida);
            return salida.toByteArray();
        } catch (Exception e) { throw new IllegalStateException("Error al generar Excel", e); }
    }

    public byte[] pdf(List<ActividadGrupoUsuarioDTO> datos, LocalDate desde, LocalDate hasta) {
        try (var salida = new ByteArrayOutputStream()) {
            var documento = new Document(PageSize.A4.rotate(), 28, 28, 35, 30);
            PdfWriter.getInstance(documento, salida);
            documento.open();
            documento.add(new Paragraph(COOPERATIVA, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13)));
            documento.add(new Paragraph(SIGLA, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11)));
            documento.add(new Paragraph("ACTIVIDADES POR GRUPO DE USUARIOS", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15)));
            documento.add(new Paragraph("Período: " + desde + " a " + hasta + "  |  Registros: " + datos.size()));
            documento.add(new Paragraph(" "));
            var tabla = tablaAnchos(15, 13, 12, 17, 29, 8, 10);
            for (String columna : COLUMNAS) celdaSimple(tabla, columna, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9));
            for (var a : datos) {
                for (String valor : new String[]{a.fechaHora().format(FECHA), a.usuario(), a.modulo(), a.accion(), a.descripcion(),
                        a.resultado() == null ? "NO DISPONIBLE" : a.resultado(),
                        a.ipOrigen() == null ? "NO DISPONIBLE" : a.ipOrigen()}) {
                    celdaSimple(tabla, valor, FontFactory.getFont(FontFactory.HELVETICA, 8));
                }
            }
            documento.add(tabla);
            documento.close();
            return salida.toByteArray();
        } catch (Exception e) { throw new IllegalStateException("Error al generar PDF", e); }
    }
}
