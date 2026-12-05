package co.assip.erp.tesoreria.informes.concentracionbancaria;

import co.assip.erp.tesoreria.informes.concentracionbancaria.dto.ConcentracionBancariaResponseDTO;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Exportación independiente de los informes de Tesorería. */
public final class ConcentracionBancariaExcel {
    private ConcentracionBancariaExcel() {}

    public static byte[] informe(ConcentracionBancariaResponseDTO datos) throws IOException {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            var hoja = libro.createSheet("Concentración bancaria");
            var formato = formatoMoneda(libro);
            fila(hoja, formato, "COOPVALLE - CONCENTRACIÓN BANCARIA");
            fila(hoja, formato, "Corte", datos.fechaCorte(), "Modalidad", datos.modalidad());
            fila(hoja, formato, "Estado", datos.estado(), "Grupo", datos.grupo());
            for (var agencia : datos.agencias()) {
                fila(hoja, formato, "Agencia", agencia.get("codigo_agencia"), agencia.get("nombre_agencia"));
            }
            fila(hoja, formato, "HHI", datos.hhi(), "Top 1 (%)", datos.top1(), "Top 2 (%)", datos.top2());
            for (String alerta : datos.alertas()) fila(hoja, formato, "Alerta", alerta);
            fila(hoja, formato, "Agencia", "Nombre agencia", "Cuenta", "Descripción", "Banco", "Saldo", "Participación (%)");
            for (var cuenta : datos.filas()) {
                fila(hoja, formato, cuenta.get("codigo_agencia"), cuenta.get("nombre_agencia"),
                        cuenta.get("codigo_cuenta"), cuenta.get("nombre_cuenta"), cuenta.get("nombre_banco"), cuenta.get("saldo"), cuenta.get("participacion"));
            }
            fila(hoja, formato, "TOTAL CONOCIDO", null, null, null, null, datos.total());
            anchos(hoja, 18, 42, 22, 60, 30, 25, 22);
            var historico = libro.createSheet("Historico");
            fila(historico, formato, "Corte", "Agencia", "Nombre agencia", "Banco", "Estado", "Saldo");
            for (var mes : datos.historico()) {
                fila(historico, formato, mes.get("corte"), mes.get("codigo_agencia"),
                        mes.get("nombre_agencia"), mes.get("nombre_banco"), mes.get("estado"), mes.get("saldo"));
            }
            anchos(historico, 18, 15, 45, 30, 20, 25);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    public static byte[] auxiliar(Map<String, Object> datos) throws IOException {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            var hoja = libro.createSheet("Auxiliar");
            var formato = formatoMoneda(libro);
            escribirAuxiliar(hoja, formato, datos);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    public static byte[] auxiliares(List<Map<String, Object>> datos) throws IOException {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            var formato = formatoMoneda(libro);
            var indice = libro.createSheet("Resumen");
            fila(indice, formato, "Hoja", "Agencia", "Nombre agencia", "Cuenta", "Descripción",
                    "Saldo inicial", "Débitos", "Créditos", "Saldo final", "Saldo informe", "Diferencia");
            int consecutivo = 0;
            for (var auxiliar : datos) {
                String nombre = "A" + (++consecutivo) + "_" + auxiliar.get("codigo_agencia")
                        + "_" + auxiliar.get("codigo_cuenta");
                nombre = org.apache.poi.ss.util.WorkbookUtil.createSafeSheetName(nombre);
                var hoja = libro.createSheet(nombre);
                escribirAuxiliar(hoja, formato, auxiliar);
                fila(indice, formato, nombre, auxiliar.get("codigo_agencia"), auxiliar.get("nombre_agencia"),
                        auxiliar.get("codigo_cuenta"), auxiliar.get("nombre_cuenta"), auxiliar.get("saldo_inicial"),
                        auxiliar.get("total_debitos"), auxiliar.get("total_creditos"), auxiliar.get("saldo_final"),
                        auxiliar.get("saldo_informe"), auxiliar.get("diferencia"));
            }
            anchos(indice, 30, 15, 35, 22, 60, 25, 25, 25, 25, 25, 25);
            indice.createFreezePane(0, 1);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private static void escribirAuxiliar(Sheet hoja, CellStyle formato, Map<String, Object> datos) {
        fila(hoja, formato, "COOPVALLE - AUXILIAR DE CONCENTRACIÓN BANCARIA");
        fila(hoja, formato, "Agencia", datos.get("codigo_agencia"), datos.get("nombre_agencia"));
        fila(hoja, formato, "Cuenta", datos.get("codigo_cuenta"), datos.get("nombre_cuenta"));
        fila(hoja, formato, "Cierre base", datos.get("fecha_cierre"), "Corte", datos.get("fecha_corte"));
        fila(hoja, formato, "Saldo inicial", datos.get("saldo_inicial"));
        fila(hoja, formato, "Fecha", "Tipo", "Número", "Detalle", "Débito", "Crédito", "Saldo acumulado");
        if (datos.get("movimientos") instanceof List<?> movimientos) {
            for (Object elemento : movimientos) {
                if (elemento instanceof Map<?, ?> m) {
                    fila(hoja, formato, m.get("fecha_auxiliar"), m.get("tipo_comprobante"),
                            m.get("numero_comprobante"), m.get("detalle_movimiento"),
                            m.get("valor_debito"), m.get("valor_credito"), m.get("saldo_acumulado"));
                }
            }
        }
        fila(hoja, formato, "TOTALES", null, null, null, datos.get("total_debitos"),
                datos.get("total_creditos"), datos.get("saldo_final"));
        fila(hoja, formato, "Saldo informe", datos.get("saldo_informe"));
        fila(hoja, formato, "Diferencia", datos.get("diferencia"));
        anchos(hoja, 22, 22, 24, 75, 25, 25, 25);
    }

    private static CellStyle formatoMoneda(Workbook libro) {
        CellStyle estilo = libro.createCellStyle();
        estilo.setDataFormat(libro.createDataFormat().getFormat("#,##0.00;[Red]-#,##0.00"));
        return estilo;
    }

    private static void fila(Sheet hoja, CellStyle formato, Object... valores) {
        Row fila = hoja.createRow(hoja.getPhysicalNumberOfRows());
        for (int i = 0; i < valores.length; i++) {
            Cell celda = fila.createCell(i);
            Object valor = valores[i];
            if (valor instanceof Number numero) {
                celda.setCellValue(numero.doubleValue());
                celda.setCellStyle(formato);
            } else if (valor != null) {
                celda.setCellValue(valor.toString());
            }
        }
    }

    private static void anchos(Sheet hoja, int... anchos) {
        for (int i = 0; i < anchos.length; i++) {
            hoja.setColumnWidth(i, anchos[i] * 256);
        }
    }
}
