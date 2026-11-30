package co.assip.erp.oficial_cumplimiento.uiaf.productos;

import co.assip.erp.oficial_cumplimiento.uiaf.productos.dto.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ProductosUiafExcelService {
    private static final String[] COLUMNAS_PRODUCTOS = {
            "CSC", "PRODUCTO", "TIPO PRODUCTO", "FECHA APERTURA", "MUNICIPIO",
            "ESTADO", "VALOR ENTRADAS", "VALOR SALIDAS", "VALOR SALDO",
            "VALOR REAL", "DIFERENCIA", "CEDULA", "AGENCIA", "ESTADO CTA", "NOMBRE"
    };
    private static final String[] COLUMNAS_TITULARES = {
            "CSC", "PRODUCTO", "TIPO PRODUCTO", "ROL", "TIPO ID",
            "DOCUMENTO", "DV", "NOMBRES", "APELLIDOS", "RAZON SOCIAL"
    };

    public byte[] productos(List<ProductoUiafDTO> datos) throws IOException {
        try (Workbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("PRODUCTOS");
            CellStyle cabecera = estiloCabecera(libro);
            CellStyle numero = estiloNumero(libro);
            encabezado(hoja, COLUMNAS_PRODUCTOS, cabecera);
            int filaActual = 1;
            for (ProductoUiafDTO p : datos) {
                Row fila = hoja.createRow(filaActual++);
                numerico(fila, 0, p.csc(), numero);
                texto(fila, 1, p.producto());
                texto(fila, 2, p.tipoProducto());
                texto(fila, 3, p.fechaApertura() == null ? "" : p.fechaApertura().toString());
                texto(fila, 4, p.municipio());
                texto(fila, 5, p.estado());
                monetario(fila, 6, p.valorEntradas(), numero);
                monetario(fila, 7, p.valorSalidas(), numero);
                monetario(fila, 8, p.valorSaldo(), numero);
                if (p.valorReal() != null) {
                    monetario(fila, 9, p.valorReal(), numero);
                }
                if (p.valorReal() != null) {
                    BigDecimal diferencia = redondear(p.valorSaldo()).subtract(redondear(p.valorReal()));
                    monetario(fila, 10, diferencia, numero);
                }
                texto(fila, 11, p.documento());
                texto(fila, 12, p.agencia());
                texto(fila, 13, p.estadoCuenta());
                texto(fila, 14, p.nombre());
            }
            terminar(hoja, COLUMNAS_PRODUCTOS.length, filaActual);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    public byte[] titulares(List<ProductoTitularUiafDTO> datos) throws IOException {
        try (Workbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("TITULARES");
            CellStyle cabecera = estiloCabecera(libro);
            CellStyle numero = estiloNumero(libro);
            encabezado(hoja, COLUMNAS_TITULARES, cabecera);
            int filaActual = 1;
            for (ProductoTitularUiafDTO p : datos) {
                Row fila = hoja.createRow(filaActual++);
                numerico(fila, 0, p.csc(), numero);
                texto(fila, 1, p.producto());
                texto(fila, 2, p.tipoProducto());
                texto(fila, 3, p.rol());
                texto(fila, 4, p.tipoId());
                texto(fila, 5, p.documento());
                texto(fila, 6, p.dv());
                texto(fila, 7, p.nombres());
                texto(fila, 8, p.apellidos());
                texto(fila, 9, p.razonSocial());
            }
            terminar(hoja, COLUMNAS_TITULARES.length, filaActual);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private CellStyle estiloCabecera(Workbook libro) {
        CellStyle estilo = libro.createCellStyle();
        Font fuente = libro.createFont();
        fuente.setBold(true);
        estilo.setFont(fuente);
        estilo.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return estilo;
    }

    private CellStyle estiloNumero(Workbook libro) {
        CellStyle estilo = libro.createCellStyle();
        estilo.setDataFormat(libro.createDataFormat().getFormat("0;-0;0"));
        return estilo;
    }

    private void encabezado(Sheet hoja, String[] nombres, CellStyle estilo) {
        Row fila = hoja.createRow(0);
        for (int i = 0; i < nombres.length; i++) {
            Cell celda = fila.createCell(i, CellType.STRING);
            celda.setCellValue(nombres[i]);
            celda.setCellStyle(estilo);
        }
    }

    private void texto(Row fila, int columna, String valor) {
        fila.createCell(columna, CellType.STRING).setCellValue(valor == null ? "" : valor);
    }

    private void numerico(Row fila, int columna, long valor, CellStyle estilo) {
        Cell celda = fila.createCell(columna, CellType.NUMERIC);
        celda.setCellValue(valor);
        celda.setCellStyle(estilo);
    }

    private BigDecimal redondear(BigDecimal valor) {
        return (valor == null ? BigDecimal.ZERO : valor).setScale(0, RoundingMode.HALF_UP);
    }

    private void monetario(Row fila, int columna, BigDecimal valor, CellStyle estilo) {
        Cell celda = fila.createCell(columna, CellType.NUMERIC);
        celda.setCellValue(redondear(valor).doubleValue());
        celda.setCellStyle(estilo);
    }

    private void terminar(Sheet hoja, int columnas, int siguienteFila) {
        hoja.createFreezePane(0, 1);
        hoja.setAutoFilter(new CellRangeAddress(0, Math.max(1, siguienteFila - 1), 0, columnas - 1));
        for (int i = 0; i < columnas; i++) {
            hoja.setColumnWidth(i, Math.min(42, i == columnas - 1 ? 38 : 20) * 256);
        }
    }
}
