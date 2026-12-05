package co.assip.erp.tesoreria.informes.limites_efectivo;

import co.assip.erp.tesoreria.informes.limites_efectivo.dto.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;

public final class LimitesEfectivoExportador {
    private LimitesEfectivoExportador() {}

    private static final String[] CAMPOS = {
        "codigo_agencia", "nombre_agencia", "codigo_caja", "nombre_caja", "tipo_caja",
        "fecha_contable", "estado_provision", "efectivo_inicio", "ingresos", "egresos",
        "efectivo_total", "saldo_ventanilla", "saldo_caja_interna", "fondo_sugerido_ventanilla",
        "limite_maximo_ventanilla", "saldo_minimo_caja", "saldo_maximo_caja", "exceso_ventanilla",
        "bajo_fondo_ventanilla", "exceso_caja", "deficit_caja", "estado_control",
        "provisiones_anteriores", "observaciones"
    };
    private static final String[] TITULOS = {
        "Agencia", "Nombre agencia", "Caja", "Nombre caja", "Tipo", "Fecha operativa",
        "Estado provisión", "Efectivo inicial", "Ingresos", "Egresos", "Efectivo total",
        "Ventanilla", "Caja interna", "Fondo sugerido", "Máximo ventanilla", "Mínimo caja",
        "Máximo caja", "Exceso ventanilla", "Bajo fondo sugerido", "Exceso caja", "Déficit caja",
        "Estado control", "Provisiones anteriores abiertas", "Observaciones"
    };

    public static byte[] excel(LimitesEfectivoInformeDTO informe, LimitesEfectivoFiltrosDTO f)
            throws IOException {
        try (var wb = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            CellStyle encabezado = wb.createCellStyle();
            encabezado.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            encabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font font = wb.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            encabezado.setFont(font);
            CellStyle moneda = wb.createCellStyle();
            moneda.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));
            CellStyle alerta = wb.createCellStyle();
            alerta.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            alerta.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Sheet resumen = wb.createSheet("Resumen");
            int i = 0;
            filaResumen(resumen, i++, "Modalidad", f.modalidad(), moneda);
            filaResumen(resumen, i++, "Fecha", "FECHA".equals(f.modalidad()) ? f.fecha() : "Fechas distintas: no consolidar saldos", moneda);
            for (var e : informe.resumen().entrySet()) {
                filaResumen(resumen, i++, e.getKey(), e.getValue(), moneda);
            }
            filaResumen(resumen, i++, "Agencia", "Cajas incluidas", moneda);
            var grupos = new LinkedHashMap<String, Integer>();
            for (var r : informe.filas()) {
                grupos.merge(r.get("codigo_agencia") + " - " + r.get("nombre_agencia"), 1, Integer::sum);
            }
            for (var e : grupos.entrySet()) {
                filaResumen(resumen, i++, e.getKey(), e.getValue(), moneda);
            }
            resumen.setColumnWidth(0, 14000);
            resumen.setColumnWidth(1, 14000);
            detalle(wb.createSheet("Detalle de cajas"), informe.filas(), encabezado, moneda, alerta);
            detalle(wb.createSheet("Alertas"), informe.filas().stream()
                    .filter(r -> !"NORMAL".equals(r.get("estado_control"))
                            || ((Number) r.get("provisiones_anteriores")).longValue() > 0).toList(),
                    encabezado, moneda, alerta);
            wb.write(out);
            return out.toByteArray();
        }
    }

    private static void filaResumen(Sheet s, int i, String nombre, Object valor, CellStyle moneda) {
        Row row = s.createRow(i);
        row.createCell(0).setCellValue(nombre);
        escribir(row.createCell(1), valor, moneda);
    }

    private static void detalle(Sheet s, List<Map<String, Object>> filas,
            CellStyle encabezado, CellStyle moneda, CellStyle alerta) {
        Row cab = s.createRow(0);
        for (int j = 0; j < TITULOS.length; j++) {
            Cell cell = cab.createCell(j);
            cell.setCellValue(TITULOS[j]);
            cell.setCellStyle(encabezado);
        }
        int i = 1;
        for (var r : filas) {
            Row row = s.createRow(i++);
            for (int j = 0; j < CAMPOS.length; j++) {
                Cell cell = row.createCell(j);
                escribir(cell, r.get(CAMPOS[j]), moneda);
                if (j == 21 && !"NORMAL".equals(r.get("estado_control"))) {
                    cell.setCellStyle(alerta);
                }
            }
        }
        s.createFreezePane(0, 1);
        s.setAutoFilter(new CellRangeAddress(0, i - 1, 0, TITULOS.length - 1));
        for (int j = 0; j < TITULOS.length; j++) {
            s.autoSizeColumn(j);
            s.setColumnWidth(j, Math.min(16000, s.getColumnWidth(j) + 700));
        }
    }

    private static void escribir(Cell cell, Object valor, CellStyle moneda) {
        if (valor instanceof Number n) {
            cell.setCellValue(n.doubleValue());
            if (valor instanceof java.math.BigDecimal) {
                cell.setCellStyle(moneda);
            }
        } else if (valor != null) {
            cell.setCellValue(valor.toString());
        }
    }
}
