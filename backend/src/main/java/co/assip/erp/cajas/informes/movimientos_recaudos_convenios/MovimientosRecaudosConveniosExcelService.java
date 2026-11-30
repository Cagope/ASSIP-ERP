package co.assip.erp.cajas.informes.movimientos_recaudos_convenios;

import co.assip.erp.cajas.informes.movimientos_recaudos_convenios.dto.MovimientosRecaudosConveniosItemDTO;
import co.assip.erp.cajas.informes.movimientos_recaudos_convenios.dto.MovimientosRecaudosConveniosRequestDTO;
import co.assip.erp.cajas.informes.movimientos_recaudos_convenios.dto.MovimientosRecaudosConveniosResultadoDTO;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class MovimientosRecaudosConveniosExcelService {

    public byte[] generar(MovimientosRecaudosConveniosRequestDTO filtro,
                          MovimientosRecaudosConveniosResultadoDTO resultado) {
        try (XSSFWorkbook libro = new XSSFWorkbook();
             ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("Movimientos recaudos");
            hoja.setDisplayGridlines(false);
            CellStyle titulo = estilo(libro, IndexedColors.DARK_GREEN, true, true);
            CellStyle cabecera = estilo(libro, IndexedColors.DARK_GREEN, true, true);
            CellStyle resumen = estilo(libro, IndexedColors.GREY_25_PERCENT, false, true);
            CellStyle moneda = libro.createCellStyle();
            moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00;[Red](#,##0.00)"));
            CellStyle fecha = libro.createCellStyle();
            fecha.setDataFormat(libro.createDataFormat().getFormat("dd/mm/yyyy"));
            CellStyle totalMoneda = libro.createCellStyle();
            totalMoneda.cloneStyleFrom(moneda);
            Font negrita = libro.createFont();
            negrita.setBold(true);
            totalMoneda.setFont(negrita);

            Row primera = hoja.createRow(0);
            hoja.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 7));
            Cell encabezado = primera.createCell(0);
            encabezado.setCellValue("COOPVALLE - MOVIMIENTOS DE RECAUDOS DE CONVENIOS");
            encabezado.setCellStyle(titulo);
            Row periodo = hoja.createRow(2);
            periodo.createCell(0).setCellValue("AGENCIA (ID)");
            periodo.createCell(1).setCellValue(filtro.getIdAgencia());
            periodo.createCell(2).setCellValue("DESDE");
            periodo.createCell(3).setCellValue(filtro.getFechaDesde().toString());
            periodo.createCell(4).setCellValue("HASTA");
            periodo.createCell(5).setCellValue(filtro.getFechaHasta().toString());
            Row convenio = hoja.createRow(3);
            convenio.createCell(0).setCellValue("CONVENIO");
            convenio.createCell(1).setCellValue(filtro.getIdConvenio() == null
                ? "TODOS" : "ID " + filtro.getIdConvenio());

            String[] columnas = {"FECHA", "CÓDIGO CONVENIO", "CONVENIO", "CUENTA DESTINO",
                "NÚMERO DE FACTURA", "RC", "ESTADO", "VALOR RECAUDO"};
            Row titulos = hoja.createRow(5);
            for (int i = 0; i < columnas.length; i++) {
                Cell celda = titulos.createCell(i);
                celda.setCellValue(columnas[i]);
                celda.setCellStyle(cabecera);
            }
            int indice = 6;
            for (MovimientosRecaudosConveniosItemDTO item : resultado.getItems()) {
                Row fila = hoja.createRow(indice++);
                Cell celdaFecha = fila.createCell(0);
                LocalDate f = item.getFechaRecaudo();
                if (f != null) {
                    celdaFecha.setCellValue(java.sql.Date.valueOf(f));
                    celdaFecha.setCellStyle(fecha);
                }
                texto(fila, 1, item.getCodigoConvenio());
                texto(fila, 2, item.getNombreConvenio());
                texto(fila, 3, item.getCodigoCuenta());
                texto(fila, 4, item.getNumeroFactura());
                texto(fila, 5, item.getNumeroComprobante());
                texto(fila, 6, item.getEstadoRecaudo());
                numero(fila, 7, item.getValorRecaudo(), moneda);
            }
            hoja.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(5,
                Math.max(5, indice - 1), 0, 7));
            hoja.createFreezePane(0, 6);
            indice++;
            resumen(hoja, indice++, "CANTIDAD TOTAL", resultado.getCantidadRecaudos(), resumen);
            resumen(hoja, indice++, "CANTIDAD PROCESADOS", resultado.getCantidadProcesados(), resumen);
            resumen(hoja, indice++, "CANTIDAD RECIBIDOS", resultado.getCantidadRecibidos(), resumen);
            importe(hoja, indice++, "VALOR PROCESADO", resultado.getValorProcesado(), totalMoneda, resumen);
            importe(hoja, indice++, "VALOR RECIBIDO", resultado.getValorRecibido(), totalMoneda, resumen);
            importe(hoja, indice, "TOTAL RECAUDOS", resultado.getValorTotal(), totalMoneda, resumen);
            int[] anchos = {4000, 4800, 10500, 5000, 6200, 4000, 4200, 5500};
            for (int i = 0; i < anchos.length; i++) hoja.setColumnWidth(i, anchos[i]);
            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No fue posible generar el Excel de movimientos de recaudos.", e);
        }
    }

    private static CellStyle estilo(Workbook libro, IndexedColors color,
                                   boolean fondo, boolean negrita) {
        CellStyle estilo = libro.createCellStyle();
        if (fondo) {
            estilo.setFillForegroundColor(color.getIndex());
            estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        Font fuente = libro.createFont();
        fuente.setBold(negrita);
        if (fondo) fuente.setColor(IndexedColors.WHITE.getIndex());
        estilo.setFont(fuente);
        return estilo;
    }

    private static void texto(Row fila, int columna, String valor) {
        fila.createCell(columna).setCellValue(valor == null ? "" : valor);
    }

    private static void numero(Row fila, int columna, BigDecimal valor, CellStyle estilo) {
        Cell celda = fila.createCell(columna);
        celda.setCellValue(valor == null ? 0 : valor.doubleValue());
        celda.setCellStyle(estilo);
    }

    private static void resumen(Sheet hoja, int fila, String etiqueta, Integer valor,
                                CellStyle estilo) {
        Row r = hoja.createRow(fila);
        r.createCell(5).setCellValue(etiqueta);
        Cell celda = r.createCell(7);
        celda.setCellValue(valor == null ? 0 : valor);
        celda.setCellStyle(estilo);
    }

    private static void importe(Sheet hoja, int fila, String etiqueta, BigDecimal valor,
                                CellStyle moneda, CellStyle etiquetaEstilo) {
        Row r = hoja.createRow(fila);
        Cell celda = r.createCell(5);
        celda.setCellValue(etiqueta);
        celda.setCellStyle(etiquetaEstilo);
        numero(r, 7, valor, moneda);
    }
}
