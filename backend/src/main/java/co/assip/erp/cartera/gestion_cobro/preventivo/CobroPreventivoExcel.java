package co.assip.erp.cartera.gestion_cobro.preventivo;

import co.assip.erp.cartera.gestion_cobro.preventivo.dto.CobroPreventivoResponseDTO;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class CobroPreventivoExcel {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public Archivo generar(CobroPreventivoResponseDTO resultado) throws IOException {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            // Primera hoja: estructura original del proveedor, sin títulos adicionales.
            Sheet proveedor = libro.createSheet("Sheet1 (2)");
            Row encabezado = proveedor.createRow(0);
            texto(encabezado, 0, "celular ");
            texto(encabezado, 3, "nombre ");
            texto(encabezado, 4, "fecha");
            int[] anchosProveedor = {18, 8, 16, 45, 16};
            for (int i = 0; i < anchosProveedor.length; i++) {
                proveedor.setColumnWidth(i, anchosProveedor[i] * 256);
            }

            // Segunda hoja: informe interno completo.
            Sheet detalle = libro.createSheet("Cuotas a vencer");
            String[] titulos = {"Agencia", "Línea de crédito", "Pagaré", "Forma de ahorros",
                    "Código de ahorros", "Documento", "Asociado", "Celular", "Vencimiento",
                    "Cuota maestro", "Capital", "Intereses", "Total cuota", "Alerta de cálculo", "Calidad"};
            CellStyle cabecera = libro.createCellStyle();
            cabecera.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
            cabecera.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font fuente = libro.createFont();
            fuente.setBold(true);
            fuente.setColor(IndexedColors.WHITE.getIndex());
            cabecera.setFont(fuente);
            CellStyle moneda = libro.createCellStyle();
            moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            Row cab = detalle.createRow(0);
            int[] anchos = {25, 35, 18, 32, 22, 18, 45, 18, 16, 20, 20, 20, 20, 55, 18};
            for (int i = 0; i < titulos.length; i++) {
                texto(cab, i, titulos[i]);
                cab.getCell(i).setCellStyle(cabecera);
                detalle.setColumnWidth(i, anchos[i] * 256);
            }
            int n = 0;
            int d = 0;
            for (Map<String, Object> fila : resultado.detalle()) {
                String celular = celularValido(fila);
                String fecha = fecha(fila.get("fecha_vencimiento"));
                // El proveedor recibe únicamente deudores principales.
                if ("TITULAR".equals(fila.get("calidad")) && !celular.isEmpty()) {
                    Row r = proveedor.createRow(++n);
                    texto(r, 0, "57" + celular);
                    r.createCell(1).setCellValue(57);
                    texto(r, 2, celular);
                    texto(r, 3, valor(fila, "asociado"));
                    texto(r, 4, fecha);
                }
                Row r = detalle.createRow(++d);
                texto(r, 0, combinado(fila, "codigo_agencia", "nombre_agencia"));
                texto(r, 1, combinado(fila, "codigo_linea_credito", "nombre_linea_credito"));
                texto(r, 2, valor(fila, "pagare"));
                texto(r, 3, combinado(fila, "codigo_forma_ahorro", "nombre_forma_ahorro"));
                texto(r, 4, valor(fila, "codigo_ahorro"));
                texto(r, 5, valor(fila, "documento"));
                texto(r, 6, valor(fila, "asociado"));
                texto(r, 7, celular.isEmpty() ? contacto(fila) : celular);
                texto(r, 8, fecha);
                numero(r, 9, fila.get("valor_cuota_maestro"), moneda);
                numero(r, 10, fila.get("capital_cuota"), moneda);
                numero(r, 11, fila.get("intereses_cuota"), moneda);
                numero(r, 12, fila.get("total_cuota"), moneda);
                texto(r, 13, valor(fila, "alerta_calculo"));
                texto(r, 14, valor(fila, "calidad"));
            }
            detalle.createFreezePane(0, 1);
            detalle.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, d, 0, 14));
            libro.setActiveSheet(0);
            libro.write(salida);
            return new Archivo(salida.toByteArray(), n);
        }
    }

    private static String valor(Map<String, Object> fila, String campo) {
        Object dato = fila.get(campo);
        return dato == null ? "" : dato.toString();
    }

    private static String combinado(Map<String, Object> fila, String codigo, String nombre) {
        return valor(fila, codigo).isEmpty() && valor(fila, nombre).isEmpty()
                ? "" : valor(fila, codigo) + " - " + valor(fila, nombre);
    }

    private static String contacto(Map<String, Object> fila) {
        for (String campo : new String[]{"celular_uno", "celular_dos", "telefono"}) {
            String dato = valor(fila, campo).trim();
            if (!dato.isEmpty()) {
                return dato;
            }
        }
        return "";
    }

    private static String celularValido(Map<String, Object> fila) {
        for (String campo : new String[]{"celular_uno", "celular_dos", "telefono"}) {
            String dato = valor(fila, campo).replaceAll("[\\s()+-]", "");
            if (dato.matches("573[0-9]{9}")) {
                dato = dato.substring(2);
            }
            if (dato.matches("3[0-9]{9}")) {
                return dato;
            }
        }
        return "";
    }

    private static String fecha(Object dato) {
        if (dato == null) {
            return "";
        }
        return LocalDate.parse(dato.toString()).format(FECHA);
    }

    private static void texto(Row fila, int columna, String dato) {
        fila.createCell(columna).setCellValue(dato);
    }

    private static void numero(Row fila, int columna, Object dato, CellStyle estilo) {
        Cell celda = fila.createCell(columna);
        celda.setCellStyle(estilo);
        if (dato instanceof Number numero) {
            celda.setCellValue(numero.doubleValue());
        }
    }

    public record Archivo(byte[] contenido, int registrosProveedor) {}
}
