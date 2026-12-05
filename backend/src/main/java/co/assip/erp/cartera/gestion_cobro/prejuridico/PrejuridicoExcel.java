package co.assip.erp.cartera.gestion_cobro.prejuridico;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

/** Relación de remisión al abogado, sin modificar los valores calculados. */
@Component
public class PrejuridicoExcel {

    public byte[] generar(PrejuridicoService.Emision emision) throws Exception {
        if (!"08".equals(emision.actuacion()) || emision.destinatarios().isEmpty()) {
            throw new IllegalArgumentException("Seleccione obligaciones para remisión.");
        }
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            CellStyle encabezado = libro.createCellStyle();
            Font fuente = libro.createFont();
            fuente.setBold(true);
            encabezado.setFont(fuente);
            encabezado.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
            encabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle moneda = libro.createCellStyle();
            moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            Sheet obligaciones = hoja(libro, encabezado, "Obligaciones", new String[]{
                "Agencia", "Línea", "Nombre línea", "Pagaré", "Documento", "Titular",
                "Vencimiento", "Días mora", "Valor inicial", "Saldo capital", "Capital vencido",
                "Intereses corrientes", "Intereses mora", "Total vencido", "Total obligación",
                "Aportes", "Ahorros", "Fecha remisión", "Abogado"
            });
            Sheet deudores = hoja(libro, encabezado, "Deudores", new String[]{
                "Agencia", "Línea", "Pagaré", "Tipo", "Documento", "Nombre", "Dirección",
                "Municipio", "Teléfono", "Celular 1", "Celular 2"
            });
            Sheet garantias = hoja(libro, encabezado, "Garantías", new String[]{
                "Agencia", "Línea", "Pagaré", "Propietario", "Matrícula", "Descripción", "Ubicación"
            });
            for (var destinatario : emision.destinatarios()) {
                Map<String, Object> c = destinatario.credito();
                Row r = obligaciones.createRow(obligaciones.getLastRowNum() + 1);
                String[] campos = {"codigo_agencia", "codigo_linea_credito", "nombre_linea_credito",
                    "pagare", "documento", "asociado", "fecha_vencimiento", "dias_mora",
                    "valor_desembolsado", "saldo_actual", "capital_vencido", "interes_corriente_estimado",
                    "interes_moratorio_estimado", "total_vencido", "total_obligacion", "aportes", "ahorros"};
                for (int i = 0; i < campos.length; i++) {
                    Object valor = c.get(campos[i]);
                    Cell celda = r.createCell(i);
                    if (i >= 7 && valor instanceof Number numero) {
                        celda.setCellValue(numero.doubleValue());
                        if (i >= 8) celda.setCellStyle(moneda);
                    } else {
                        celda.setCellValue(Objects.toString(valor, ""));
                    }
                }
                texto(r, 17, emision.corte());
                texto(r, 18, emision.abogado().get("nombre"));
                persona(deudores, c, c, "Principal");
                for (var p : filas(c, "codeudores")) {
                    persona(deudores, c, p, "Codeudor");
                }
                for (var g : filas(c, "garantias")) {
                    Row gr = garantias.createRow(garantias.getLastRowNum() + 1);
                    identificacion(gr, c);
                    texto(gr, 3, g.get("propietario"));
                    texto(gr, 4, g.get("matricula"));
                    texto(gr, 5, g.get("descripcion"));
                    texto(gr, 6, (Objects.toString(g.get("direccion"), "") + " "
                            + Objects.toString(g.get("nombre_ciudad"), "")).trim());
                }
            }
            for (Sheet hoja : libro) {
                int columnas = hoja.getRow(0).getLastCellNum();
                hoja.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(
                        0, hoja.getLastRowNum(), 0, columnas - 1));
                for (int i = 0; i < columnas; i++) {
                    hoja.autoSizeColumn(i);
                    hoja.setColumnWidth(i, Math.min(16000, hoja.getColumnWidth(i) + 768));
                }
            }
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private Sheet hoja(Workbook libro, CellStyle estilo, String nombre, String[] titulos) {
        Sheet hoja = libro.createSheet(nombre);
        Row fila = hoja.createRow(0);
        for (int i = 0; i < titulos.length; i++) {
            Cell celda = fila.createCell(i);
            celda.setCellValue(titulos[i]);
            celda.setCellStyle(estilo);
        }
        hoja.createFreezePane(0, 1);
        return hoja;
    }

    private void persona(Sheet hoja, Map<String, Object> c, Map<String, Object> p, String tipo) {
        Row r = hoja.createRow(hoja.getLastRowNum() + 1);
        identificacion(r, c);
        texto(r, 3, tipo);
        String[] campos = {"documento", "asociado", "direccion", "nombre_ciudad",
            "telefono", "celular_uno", "celular_dos"};
        for (int i = 0; i < campos.length; i++) {
            texto(r, i + 4, p.get(campos[i]));
        }
    }

    private void identificacion(Row r, Map<String, Object> c) {
        texto(r, 0, c.get("codigo_agencia"));
        texto(r, 1, c.get("codigo_linea_credito"));
        texto(r, 2, c.get("pagare"));
    }

    private void texto(Row r, int columna, Object valor) {
        r.createCell(columna).setCellValue(Objects.toString(valor, ""));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> filas(Map<String, Object> c, String clave) {
        Object valor = c.get(clave);
        return valor instanceof List<?> ? (List<Map<String, Object>>) valor : List.of();
    }
}
