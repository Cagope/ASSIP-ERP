package co.assip.erp.tesoreria.informes.operaciones_pendientes;

import co.assip.erp.tesoreria.informes.operaciones_pendientes.dto.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.*;
import java.math.BigDecimal;
import java.util.Map;

public final class OperacionesPendientesInformeExportador {
    private OperacionesPendientesInformeExportador() {}

    public static byte[] excel(OperacionesPendientesInformeDTO informe) throws IOException {
        try (var wb = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            CellStyle cab = wb.createCellStyle();
            cab.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            cab.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font font = wb.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            cab.setFont(font);
            CellStyle moneda = wb.createCellStyle();
            moneda.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));

            Sheet resumen = wb.createSheet("Resumen");
            encabezado(resumen, cab, "Indicador", "Valor");
            var r = informe.resumen();
            fila(resumen, moneda, "Fecha de consulta", informe.fechaConsulta());
            fila(resumen, moneda, "Operaciones", r.operaciones());
            fila(resumen, moneda, "Pendientes", r.pendientes());
            fila(resumen, moneda, "Parciales", r.parciales());
            fila(resumen, moneda, "Entradas pendientes", r.entradas());
            fila(resumen, moneda, "Salidas pendientes", r.salidas());
            fila(resumen, moneda, "Valor pendiente bruto", r.valorPendiente());
            fila(resumen, moneda, "Antigüedad promedio", r.antiguedadPromedio());
            fila(resumen, moneda, "Mayor antigüedad", r.mayorAntiguedad());
            fila(resumen, moneda, "Distribución por agencia", "Operaciones", "Entradas", "Salidas", "Total bruto");
            grupos(resumen, moneda, informe.porAgencia());
            fila(resumen, moneda, "Distribución por módulo", "Operaciones", "Entradas", "Salidas", "Total bruto");
            grupos(resumen, moneda, informe.porModulo());
            fila(resumen, moneda, "Distribución por proceso", "Operaciones", "Entradas", "Salidas", "Total bruto");
            grupos(resumen, moneda, informe.porProceso());
            ajustar(resumen, 5, false);

            Sheet detalle = wb.createSheet("Detalle");
            encabezado(detalle, cab, "Agencia", "Nombre agencia", "Módulo", "Proceso", "Naturaleza",
                    "Fecha documento", "Días", "Rango", "Documento", "Tercero", "Concepto",
                    "Valor original", "Valor ejecutado", "Saldo pendiente", "% ejecución", "Estado",
                    "Usuario", "Funcionario", "Fecha registro", "Última edición");
            for (var d : informe.filas()) {
                fila(detalle, moneda, d.codigoAgencia(), d.nombreAgencia(), d.moduloOrigen(),
                        d.procesoOrigen(), d.naturaleza(), d.fechaDocumento(), d.diasAntiguedad(),
                        d.rangoAntiguedad(), d.documento(), d.nombreTercero(), d.concepto(),
                        d.valorOriginal(), d.valorEjecutado(), d.saldoPendiente(), d.porcentajeEjecucion(),
                        d.estado(), d.usuarioRegistro(), d.funcionarioRegistro(), d.fechaCreacion(), d.fechaEdicion());
            }
            ajustar(detalle, 20, true);

            Sheet antiguedad = wb.createSheet("Antigüedad");
            encabezado(antiguedad, cab, "Rango", "Operaciones", "Entradas", "Salidas", "Total bruto");
            grupos(antiguedad, moneda, informe.porAntiguedad());
            ajustar(antiguedad, 5, true);
            wb.write(out);
            return out.toByteArray();
        }
    }

    private static void grupos(Sheet s, CellStyle moneda,
            Map<String, OperacionesPendientesResumenDTO> grupos) {
        grupos.forEach((k, v) -> fila(s, moneda, k, v.operaciones(), v.entradas(), v.salidas(), v.valorPendiente()));
    }

    private static void encabezado(Sheet s, CellStyle estilo, String... titulos) {
        Row row = s.createRow(0);
        for (int i = 0; i < titulos.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(titulos[i]);
            cell.setCellStyle(estilo);
        }
    }

    private static void fila(Sheet s, CellStyle moneda, Object... valores) {
        Row row = s.createRow(s.getLastRowNum() + 1);
        for (int i = 0; i < valores.length; i++) {
            Cell cell = row.createCell(i);
            Object valor = valores[i];
            if (valor instanceof Number n) {
                cell.setCellValue(n.doubleValue());
                if (valor instanceof BigDecimal) {
                    cell.setCellStyle(moneda);
                }
            } else if (valor != null) {
                cell.setCellValue(valor.toString());
            }
        }
    }

    private static void ajustar(Sheet s, int columnas, boolean filtro) {
        s.createFreezePane(0, 1);
        if (filtro && s.getLastRowNum() > 0) {
            s.setAutoFilter(new CellRangeAddress(0, s.getLastRowNum(), 0, columnas - 1));
        }
        for (int i = 0; i < columnas; i++) {
            s.autoSizeColumn(i);
            s.setColumnWidth(i, Math.min(16000, s.getColumnWidth(i) + 700));
        }
    }
}
