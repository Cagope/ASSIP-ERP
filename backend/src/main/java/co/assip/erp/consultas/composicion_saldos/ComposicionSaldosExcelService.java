package co.assip.erp.consultas.composicion_saldos;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

@Service
public class ComposicionSaldosExcelService {
    public byte[] generar(List<ComposicionSaldosService.Categoria> resumen,
                          List<ComposicionSaldosService.Detalle> detalle) throws IOException {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            CellStyle encabezado = libro.createCellStyle();
            Font fuente = libro.createFont();
            fuente.setBold(true);
            encabezado.setFont(fuente);
            CellStyle moneda = libro.createCellStyle();
            moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            CellStyle porcentaje = libro.createCellStyle();
            porcentaje.setDataFormat(libro.createDataFormat().getFormat("0.00%"));
            var hoja = libro.createSheet("Resumen");
            titulos(hoja, encabezado, "Producto", "Forma de ahorro", "Categoría", "Personas", "Saldo", "% saldo");
            Map<String, BigDecimal> totales = new HashMap<>();
            resumen.forEach(r -> totales.merge(r.codigo(), r.saldo(), BigDecimal::add));
            for (var r : resumen) {
                Row fila = hoja.createRow(hoja.getLastRowNum() + 1);
                fila.createCell(0).setCellValue(r.codigo());
                fila.createCell(1).setCellValue(r.nombreForma());
                fila.createCell(2).setCellValue(r.categoria());
                fila.createCell(3).setCellValue(r.personas());
                numero(fila, 4, r.saldo(), moneda);
                BigDecimal total = totales.get(r.codigo());
                numero(fila, 5, total.signum() == 0 ? BigDecimal.ZERO :
                        r.saldo().divide(total, 10, RoundingMode.HALF_UP), porcentaje);
            }
            var datos = libro.createSheet("Detalle");
            var errores = libro.createSheet("Errores");
            for (Sheet h : List.of(datos, errores)) {
                titulos(h, encabezado, "Producto", "Categoría", "Documento", "Nombre",
                        "Cantidad productos", "Saldo", "Error",
                        "Código agencia", "Nombre agencia", "Forma de ahorro",
                        "Dirección de residencia", "Barrio", "Municipio",
                        "Zona", "Subzona", "Teléfono", "Celular principal",
                        "Celular secundario", "Correo electrónico");
            }
            for (var d : detalle) {
                agregar(datos, d, moneda);
                if (!d.error().isEmpty()) {
                    agregar(errores, d, moneda);
                }
            }
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private void titulos(Sheet hoja, CellStyle estilo, String... nombres) {
        Row fila = hoja.createRow(0);
        for (int i = 0; i < nombres.length; i++) {
            Cell celda = fila.createCell(i);
            celda.setCellValue(nombres[i]);
            celda.setCellStyle(estilo);
            hoja.setColumnWidth(i, (nombres[i].equals("Nombre") ? 45 : 24) * 256);
        }
        hoja.createFreezePane(0, 1);
    }

    private void agregar(Sheet hoja, ComposicionSaldosService.Detalle d, CellStyle moneda) {
        Row fila = hoja.createRow(hoja.getLastRowNum() + 1);
        fila.createCell(0).setCellValue(d.codigo());
        fila.createCell(1).setCellValue(d.categoria());
        fila.createCell(2).setCellValue(d.documento());
        fila.createCell(3).setCellValue(d.nombre());
        fila.createCell(4).setCellValue(d.productos());
        numero(fila, 5, d.saldo(), moneda);
        fila.createCell(6).setCellValue(d.error());
        fila.createCell(7).setCellValue(d.codigoAgencia());
        fila.createCell(8).setCellValue(d.nombreAgencia());
        fila.createCell(9).setCellValue(d.nombreForma());
        fila.createCell(10).setCellValue(d.direccion());
        fila.createCell(11).setCellValue(d.barrio());
        fila.createCell(12).setCellValue(d.municipio());
        fila.createCell(13).setCellValue(d.zona());
        fila.createCell(14).setCellValue(d.subzona());
        fila.createCell(15).setCellValue(d.telefono());
        fila.createCell(16).setCellValue(d.celularUno());
        fila.createCell(17).setCellValue(d.celularDos());
        fila.createCell(18).setCellValue(d.correo());
    }

    private void numero(Row fila, int columna, BigDecimal valor, CellStyle estilo) {
        Cell celda = fila.createCell(columna);
        celda.setCellValue(valor.doubleValue());
        celda.setCellStyle(estilo);
    }
}
