package co.assip.erp.depositos.analisis.dashboard_depositos.base_social;

import co.assip.erp.depositos.analisis.dashboard_depositos.base_social.dto.BaseSocialResponseDTO;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.*;
import java.util.*;

@Service
public class BaseSocialExcelService {
    @SuppressWarnings("resource")
    public byte[] generar(BaseSocialResponseDTO resumen, List<Map<String, Object>> detalle) throws IOException {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            CellStyle encabezado = libro.createCellStyle();
            Font fuente = libro.createFont();
            fuente.setBold(true);
            fuente.setColor(IndexedColors.WHITE.getIndex());
            encabezado.setFont(fuente);
            encabezado.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            encabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle moneda = libro.createCellStyle();
            moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            Sheet control = libro.createSheet("Resumen");
            fila(control, 0, encabezado, moneda, "Indicador", "Valor");
            fila(control, 1, null, moneda, "Agencias", resumen.agencia());
            fila(control, 2, null, moneda, "Fecha inicial", resumen.fechaInicial());
            fila(control, 3, null, moneda, "Fecha final", resumen.fechaFinal());
            fila(control, 4, null, moneda, "Asociados iniciales", resumen.inicial().asociados());
            fila(control, 5, null, moneda, "Asociados finales", resumen.cierre().asociados());
            fila(control, 6, null, moneda, "Ingresos", resumen.ingresos());
            fila(control, 7, null, moneda, "Reingresos", resumen.reingresos());
            fila(control, 8, null, moneda, "Salidas", resumen.salidas());
            fila(control, 9, null, moneda, "Variación aportes", resumen.variacionAportes());
            Sheet evolucion = libro.createSheet("Evolución");
            fila(evolucion, 0, encabezado, moneda, "Fecha", "Asociados", "Saldo aportes",
                    "Aporte promedio", "Ingresos", "Reingresos", "Salidas");
            int n = 1;
            for (var d : resumen.evolucion()) {
                fila(evolucion, n++, null, moneda, d.fecha(), d.asociados(), d.saldoAportes(),
                        d.aportePromedio(), d.ingresos(), d.reingresos(), d.salidas());
            }
            String[] campos = {"fecha", "tipo", "documento", "nombre", "anterior", "saldo",
                    "direccion_residencia", "barrio", "ciudad_residencia", "nombre_zona",
                    "nombre_sub_zona", "telefono", "celular_uno", "celular_dos", "correo_personal"};
            String[] titulos = {"Fecha", "Tipo", "Documento", "Nombre", "Saldo anterior", "Saldo",
                    "Dirección", "Barrio", "Municipio", "Zona", "Subzona", "Teléfono",
                    "Celular 1", "Celular 2", "Correo"};
            Map<String, Sheet> hojas = new LinkedHashMap<>();
            for (String tipo : List.of("BASE SOCIAL", "INGRESO", "REINGRESO", "SALIDA", "Alertas")) {
                Sheet hoja = libro.createSheet(tipo);
                fila(hoja, 0, encabezado, moneda, (Object[]) titulos);
                hojas.put(tipo, hoja);
            }
            for (var d : detalle) {
                Object[] valores = Arrays.stream(campos).map(d::get).toArray();
                for (int indice : new int[]{2, 11, 12, 13}) {
                    if (valores[indice] != null) valores[indice] = valores[indice].toString();
                }
                Sheet hoja = hojas.get(d.get("tipo").toString());
                fila(hoja, hoja.getLastRowNum() + 1, null, moneda, valores);
                if (d.get("documento") == null || d.get("documento").toString().isBlank()) {
                    Sheet alertas = hojas.get("Alertas");
                    fila(alertas, alertas.getLastRowNum() + 1, null, moneda, valores);
                }
            }
            for (Sheet hoja : libro) {
                hoja.createFreezePane(0, 1);
                for (int c = 0; c < hoja.getRow(0).getLastCellNum(); c++) {
                    hoja.setColumnWidth(c, (c == 3 || c == 6 || c == 14 ? 36 : 22) * 256);
                }
            }
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private void fila(Sheet hoja, int indice, CellStyle encabezado, CellStyle moneda, Object... valores) {
        Row fila = hoja.createRow(indice);
        for (int i = 0; i < valores.length; i++) {
            Cell celda = fila.createCell(i);
            Object valor = valores[i];
            if (valor instanceof Number numero) {
                celda.setCellValue(numero.doubleValue());
                if (valor instanceof java.math.BigDecimal) celda.setCellStyle(moneda);
            } else if (valor != null) {
                celda.setCellValue(valor.toString());
            }
            if (encabezado != null) celda.setCellStyle(encabezado);
        }
    }
}
