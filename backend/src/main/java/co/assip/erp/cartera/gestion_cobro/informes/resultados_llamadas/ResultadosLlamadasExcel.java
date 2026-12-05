package co.assip.erp.cartera.gestion_cobro.informes.resultados_llamadas;

import java.io.ByteArrayOutputStream;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Component;
import co.assip.erp.cartera.gestion_cobro.informes.resultados_llamadas.dto.ResultadosLlamadasResumenDTO;

@Component
public class ResultadosLlamadasExcel {
    public byte[] generar(ResultadosLlamadasResumenDTO datos, String filtros) throws Exception {
        try (var libro = new SXSSFWorkbook(100); var salida = new ByteArrayOutputStream()) {
            try {
                var encabezado = libro.createCellStyle();
                var fuente = libro.createFont();
                fuente.setBold(true);
                fuente.setColor(IndexedColors.WHITE.getIndex());
                encabezado.setFont(fuente);
                encabezado.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
                encabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                var moneda = libro.createCellStyle();
                moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
                var resumen = libro.createSheet("Resumen");
                resumen.createRow(0).createCell(0).setCellValue("COOPVALLE - Resultados y seguimiento de llamadas");
                resumen.createRow(1).createCell(0).setCellValue(filtros);
                int i = 3;
                for (var e : datos.indicadores().entrySet()) {
                    var fila = resumen.createRow(i++);
                    fila.createCell(0).setCellValue(titulo(e.getKey()));
                    fila.createCell(1).setCellValue(((Number)e.getValue()).doubleValue());
                }
                resumen.setColumnWidth(0, 11000);
                tabla(libro, "Por funcionario", datos.porFuncionario(), encabezado, moneda);
                tabla(libro, "Por agencia", datos.porAgencia(), encabezado, moneda);
                tabla(libro, "Por resultado", datos.porResultado(), encabezado, moneda);
                tabla(libro, "Seguimiento", datos.seguimiento(), encabezado, moneda);
                tabla(libro, "Compromisos", datos.compromisos(), encabezado, moneda);
                tabla(libro, "Detalle", datos.detalle(), encabezado, moneda);
                libro.write(salida);
                return salida.toByteArray();
            } finally {
                libro.dispose();
            }
        }
    }

    private void tabla(SXSSFWorkbook libro, String nombre, List<Map<String, Object>> datos,
                       CellStyle encabezado, CellStyle moneda) {
        var hoja = libro.createSheet(nombre);
        if (datos.isEmpty()) {
            hoja.createRow(0).createCell(0).setCellValue("Sin registros");
            return;
        }
        var campos = new ArrayList<>(datos.get(0).keySet());
        var cabecera = hoja.createRow(0);
        for (int j = 0; j < campos.size(); j++) {
            var celda = cabecera.createCell(j);
            celda.setCellValue(titulo(campos.get(j)));
            celda.setCellStyle(encabezado);
            hoja.setColumnWidth(j, campos.get(j).contains("observacion") ? 18000 : 6500);
        }
        int i = 1;
        for (var dato : datos) {
            var fila = hoja.createRow(i++);
            for (int j = 0; j < campos.size(); j++) {
                Object valor = dato.get(campos.get(j));
                var celda = fila.createCell(j);
                if (valor instanceof Number n) {
                    celda.setCellValue(n.doubleValue());
                    if (valor instanceof java.math.BigDecimal) celda.setCellStyle(moneda);
                } else if (valor != null) {
                    String texto = valor.toString();
                    celda.setCellValue(texto.substring(0, Math.min(texto.length(), 32767)));
                }
            }
        }
        hoja.createFreezePane(0, 1);
        hoja.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, i - 1, 0, campos.size() - 1));
    }

    private String titulo(String campo) {
        return campo.replace('_', ' ').toUpperCase(Locale.ROOT);
    }
}
