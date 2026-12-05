package co.assip.erp.tesoreria.informes.cuentas_compensatorias;

import co.assip.erp.tesoreria.informes.cuentas_compensatorias.dto.CuentasCompensatoriasResponseDTO;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public final class CuentasCompensatoriasExcel {
    private CuentasCompensatoriasExcel() {}

    public static byte[] generar(CuentasCompensatoriasResponseDTO datos, boolean diarios) throws IOException {
        try (var libro = new SXSSFWorkbook(100); var salida = new ByteArrayOutputStream()) {
            try {
                var moneda = libro.createCellStyle();
                moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
                var hoja = libro.createSheet("Resumen");
                fila(hoja, moneda, "COOPVALLE - CUENTAS COMPENSATORIAS");
                fila(hoja, moneda, datos.fechaInicial(), datos.fechaFinal(), datos.grupo(), datos.modalidad());
                for (var agencia : datos.agencias()) {
                    fila(hoja, moneda, agencia.get("codigo_agencia"), agencia.get("nombre_agencia"), agencia.get("fecha_cierre"));
                }
                fila(hoja, moneda, "Agencia", "Nombre agencia", "Cuenta", "Descripción", "Días",
                        "Inicial", "Final", "Promedio", "Mínimo", "Máximo",
                        "Entradas", "Salidas", "Neto", "Promedio entradas", "Promedio salidas");
                for (var registro : datos.filas()) resumen(hoja, moneda, registro);
                resumen(hoja, moneda, datos.total());
                var operativo = new java.util.LinkedHashMap<>(datos.totalOperativo());
                operativo.put("codigo_cuenta", "TOTAL OPERATIVO");
                resumen(hoja, moneda, operativo);
                for (int i = 0; i < 15; i++) hoja.setColumnWidth(i, 24 * 256);
                if (diarios) {
                    var detalle = libro.createSheet("Saldos diarios");
                    fila(detalle, moneda, "Fecha", "Agencia", "Nombre agencia", "Cuenta", "Descripción",
                            "Saldo inicial período", "Débitos día", "Créditos día", "Saldo final día");
                    for (var r : datos.diarios()) {
                        if (detalle.getLastRowNum() >= 1048575) {
                            detalle = libro.createSheet("Diarios " + libro.getNumberOfSheets());
                            fila(detalle, moneda, "Fecha", "Agencia", "Nombre agencia", "Cuenta", "Descripción",
                                    "Saldo inicial período", "Débitos día", "Créditos día", "Saldo final día");
                        }
                        fila(detalle, moneda, r.get("fecha"), r.get("codigo_agencia"), r.get("nombre_agencia"),
                                r.get("codigo_cuenta"), r.get("nombre_cuenta"), r.get("saldo_inicial"),
                                r.get("debitos"), r.get("creditos"), r.get("saldo"));
                    }
                }
                libro.write(salida);
                return salida.toByteArray();
            } finally {
                libro.dispose();
            }
        }
    }

    private static void resumen(Sheet hoja, CellStyle estilo, Map<String, Object> r) {
        fila(hoja, estilo, r.get("codigo_agencia"), r.get("nombre_agencia"),
                r.getOrDefault("codigo_cuenta", "TOTAL"), r.get("nombre_cuenta"), r.get("dias"),
                r.get("saldo_inicial"), r.get("saldo_final"), r.get("saldo_promedio"),
                r.get("saldo_minimo"), r.get("saldo_maximo"),
                r.get("entradas"), r.get("salidas"), r.get("movimiento_neto"),
                r.get("promedio_entradas"), r.get("promedio_salidas"));
    }

    private static void fila(Sheet hoja, CellStyle estilo, Object... valores) {
        var fila = hoja.createRow(hoja.getLastRowNum() + 1);
        for (int i = 0; i < valores.length; i++) {
            var celda = fila.createCell(i);
            if (valores[i] instanceof Number numero) {
                celda.setCellValue(numero.doubleValue());
                if (numero instanceof java.math.BigDecimal) celda.setCellStyle(estilo);
            } else if (valores[i] != null) {
                celda.setCellValue(valores[i].toString());
            }
        }
    }
}
