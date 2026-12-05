package co.assip.erp.contabilidad.dian.herramientas.auxiliarresumido;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class AuxiliarResumidoExcelService {

    public byte[] generar(AuxiliarResumidoService.Resultado resultado, boolean detallado) throws IOException {
        try (var libro = new SXSSFWorkbook(200);
                var salida = new ByteArrayOutputStream()) {
            var encabezado = libro.createCellStyle();
            var fuente = libro.createFont();
            fuente.setBold(true);
            encabezado.setFont(fuente);
            var moneda = libro.createCellStyle();
            moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));

            var hoja = libro.createSheet(detallado ? "AUXILIAR DETALLADO" : "AUXILIAR RESUMIDO");
            String[] columnas = {
                "CUENTA CONTABLE", "NOMBRE CUENTA", "NATURALEZA", "TIPO DOCUMENTO DIAN",
                "DOCUMENTO", "DV", "PRIMER APELLIDO", "SEGUNDO APELLIDO", "PRIMER NOMBRE",
                "SEGUNDO NOMBRE", "RAZON SOCIAL", "DIRECCION", "DEPARTAMENTO", "CIUDAD",
                "PAIS", "TOTAL DEBITOS", "TOTAL CREDITOS", "MOVIMIENTO NETO", "CANTIDAD MOVIMIENTOS"
            };
            if (detallado) {
                columnas = java.util.Arrays.copyOf(columnas, 23);
                columnas[15] = "DEBITO";
                columnas[16] = "CREDITO";
                columnas[18] = "AGENCIA";
                columnas[19] = "FECHA";
                columnas[20] = "TIPO COMPROBANTE";
                columnas[21] = "NUMERO COMPROBANTE";
                columnas[22] = "DETALLE MOVIMIENTO";
            }
            if (resultado.filas().size() >= 1_048_576) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.BAD_REQUEST,
                        "El resultado supera el límite de filas de Excel. Reduzca el rango de fechas.");
            }
            cabecera(hoja, columnas, encabezado);
            int indice = 1;
            for (var f : resultado.filas()) {
                var fila = hoja.createRow(indice++);
                String[] textos = {
                    f.cuenta(),
                    f.nombreCuenta(),
                    f.naturaleza(),
                    f.tipoDocumento(),
                    f.documento(),
                    f.dv(),
                    f.primerApellido(),
                    f.segundoApellido(),
                    f.primerNombre(),
                    f.segundoNombre(),
                    f.razonSocial(),
                    f.direccion(),
                    f.departamento(),
                    f.ciudad(),
                    f.pais()
                };
                for (int i = 0; i < textos.length; i++) {
                    fila.createCell(i).setCellValue(textos[i]);
                }
                numero(fila, 15, f.totalDebitos().doubleValue(), moneda);
                numero(fila, 16, f.totalCreditos().doubleValue(), moneda);
                numero(fila, 17, f.movimientoNeto().doubleValue(), moneda);
                if (detallado) {
                    fila.createCell(18).setCellValue(f.agencia());
                    fila.createCell(19).setCellValue(f.fecha());
                    fila.createCell(20).setCellValue(f.tipoComprobante());
                    fila.createCell(21).setCellValue(f.numeroComprobante());
                    fila.createCell(22).setCellValue(f.detalleMovimiento());
                } else {
                    fila.createCell(18).setCellValue(f.cantidadMovimientos());
                }
            }
            hoja.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, indice - 1, 0, columnas.length - 1));
            var alertas = libro.createSheet("ALERTAS TERCEROS");
            cabecera(alertas, new String[]{"DOCUMENTO", "NOMBRE", "CAMPOS FALTANTES"}, encabezado);
            indice = 1;
            for (var a : resultado.alertas()) {
                var fila = alertas.createRow(indice++);
                fila.createCell(0).setCellValue(a.documento());
                fila.createCell(1).setCellValue(a.nombre());
                fila.createCell(2).setCellValue(a.camposFaltantes());
            }
            alertas.setColumnWidth(2, 80 * 256);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private void cabecera(Sheet hoja, String[] columnas, CellStyle estilo) {
        var fila = hoja.createRow(0);
        for (int i = 0; i < columnas.length; i++) {
            var celda = fila.createCell(i);
            celda.setCellValue(columnas[i]);
            celda.setCellStyle(estilo);
            hoja.setColumnWidth(i, 25 * 256);
        }
        hoja.createFreezePane(0, 1);
    }

    private void numero(Row fila, int columna, double valor, CellStyle estilo) {
        var celda = fila.createCell(columna);
        celda.setCellValue(valor);
        celda.setCellStyle(estilo);
    }
}
