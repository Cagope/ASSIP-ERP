package co.assip.erp.nomina.informes.planta_personal;

import co.assip.erp.nomina.informes.planta_personal.dto.PlantaPersonalInformeDTO;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Objects;

public final class PlantaPersonalExportador {
    private PlantaPersonalExportador() { }

    public static byte[] generar(PlantaPersonalInformeDTO informe) throws IOException {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            var hoja = libro.createSheet("Planta de personal");
            var estilo = libro.createCellStyle();
            var fuente = libro.createFont();
            fuente.setBold(true);
            fuente.setColor(IndexedColors.WHITE.getIndex());
            estilo.setFont(fuente);
            estilo.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var moneda = libro.createCellStyle();
            moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            String[] columnas = {"Agencia", "Documento", "Nombre", "Cargo", "Sección",
                    "Tipo de contrato", "Fecha ingreso", "Fecha terminación", "Antigüedad (meses)",
                    "Salario base", "Periodicidad", "Estado"};
            var encabezado = hoja.createRow(0);
            for (int i = 0; i < columnas.length; i++) {
                var celda = encabezado.createCell(i);
                celda.setCellValue(columnas[i]);
                celda.setCellStyle(estilo);
            }
            int indice = 1;
            for (var f : informe.filas()) {
                var fila = hoja.createRow(indice++);
                Object[] valores = {f.agencia(), f.documento(), f.nombre(), f.cargo(), f.seccion(),
                        f.tipoContrato(), f.fechaInicio(), f.fechaFin(), f.antiguedadMeses(),
                        f.salarioBase(), f.periodoPago(), f.estado()};
                for (int i = 0; i < valores.length; i++) {
                    var celda = fila.createCell(i);
                    if (valores[i] instanceof Number n) {
                        celda.setCellValue(n.doubleValue());
                    } else {
                        celda.setCellValue(Objects.toString(valores[i], ""));
                    }
                    if (i == 9) celda.setCellStyle(moneda);
                }
            }
            hoja.createFreezePane(0, 1);
            hoja.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, indice - 1, 0, 11));
            for (int i = 0; i < columnas.length; i++) {
                hoja.autoSizeColumn(i);
                hoja.setColumnWidth(i, Math.min(15000, hoja.getColumnWidth(i) + 512));
            }
            var resumen = libro.createSheet("Resumen activos");
            resumen.createRow(0).createCell(0).setCellValue("Empleados activos");
            resumen.getRow(0).createCell(1).setCellValue(informe.empleados());
            resumen.createRow(1).createCell(0).setCellValue("Contratos activos");
            resumen.getRow(1).createCell(1).setCellValue(informe.contratos());
            resumen.createRow(2).createCell(0).setCellValue("Salarios base activos");
            var total = resumen.getRow(2).createCell(1);
            total.setCellValue(informe.totalSalarios().doubleValue());
            total.setCellStyle(moneda);
            resumen.autoSizeColumn(0);
            resumen.autoSizeColumn(1);
            libro.write(salida);
            return salida.toByteArray();
        }
    }
}
