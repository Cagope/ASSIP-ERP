package co.assip.erp.contabilidad.dian.formatos.formato1007;

import java.io.*;
import java.util.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;

@Service
public class Formato1007ExcelService {
    public byte[] generar(Formato1007Service.Resultado resultado, String modalidad) throws IOException {
        List<String> columnas = new ArrayList<>();
        List<Map<String, Object>> datos;
        switch (modalidad) {
            case "FORMATO" -> {
                columnas.addAll(List.of("concepto", "tipo_documento", "documento", "primer_apellido",
                        "segundo_apellido", "primer_nombre", "otros_nombres", "razon_social", "pais"));
                columnas.addAll(Formato1007Service.COLUMNAS);
                datos = resultado.filas();
            }
            case "SOPORTE" -> {
                columnas.addAll(List.of("concepto", "tipo_documento", "documento", "nombre_tercero", "agencia", "fecha_auxiliar",
                        "tipo_comprobante", "numero_comprobante", "codigo_cuenta", "nombre_cuenta",
                        "detalle_movimiento", "estado_movimiento", "debito", "credito", "base", "operacion", "metodo",
                        "columna", "valor", "valor_aplicado", "resultado"));
                datos = resultado.soporte();
            }
            case "INCONSISTENCIAS" -> {
                columnas.addAll(List.of("motivo", "concepto", "tipo_documento", "documento", "agencia",
                        "fecha_auxiliar", "tipo_comprobante", "numero_comprobante", "codigo_cuenta", "detalle_movimiento",
                        "columna", "valor"));
                columnas.addAll(Formato1007Service.COLUMNAS);
                datos = resultado.alertas();
            }
            default -> throw new IllegalArgumentException("Modalidad inválida");
        }
        try (var libro = new SXSSFWorkbook(200); var salida = new ByteArrayOutputStream()) {
            try {
                var hoja = libro.createSheet(modalidad);
                var encabezado = libro.createCellStyle();
                var fuente = libro.createFont();
                fuente.setBold(true);
                fuente.setColor(IndexedColors.WHITE.getIndex());
                encabezado.setFont(fuente);
                encabezado.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
                encabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                var moneda = libro.createCellStyle();
                moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
                var cab = hoja.createRow(0);
                for (int i = 0; i < columnas.size(); i++) {
                    var celda = cab.createCell(i);
                    celda.setCellValue(columnas.get(i).equals("DEVOLUCIONES") ? "DEVOLUCIONES, REBAJAS Y DESCUENTOS" : columnas.get(i).replace('_', ' ').toUpperCase(Locale.ROOT));
                    celda.setCellStyle(encabezado);
                    hoja.setColumnWidth(i, 25 * 256);
                }
                int numero = 1;
                for (var dato : datos) {
                    var fila = hoja.createRow(numero++);
                    for (int i = 0; i < columnas.size(); i++) {
                        var celda = fila.createCell(i);
                        Object valor = dato.get(columnas.get(i));
                        if (valor instanceof Number n) {
                            celda.setCellValue(n.doubleValue());
                            celda.setCellStyle(moneda);
                        } else {
                            celda.setCellValue(Objects.toString(valor, "").trim());
                        }
                    }
                }
                hoja.createFreezePane(0, 1);
                hoja.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, numero - 1, 0, columnas.size() - 1));
                libro.write(salida);
                return salida.toByteArray();
            } finally {
                libro.dispose();
            }
        }
    }
}
