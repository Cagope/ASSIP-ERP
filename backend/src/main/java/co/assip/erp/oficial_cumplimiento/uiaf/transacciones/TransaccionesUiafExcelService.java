package co.assip.erp.oficial_cumplimiento.uiaf.transacciones;

import co.assip.erp.oficial_cumplimiento.uiaf.transacciones.dto.TransaccionUiafDTO;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/** Archivo diagnóstico; no sustituye el diseño oficial de intercambio UIAF. */
@Service
public class TransaccionesUiafExcelService {
    public byte[] generarDiagnostico(List<TransaccionUiafDTO> datos) throws IOException {
        try (Workbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("CANDIDATOS");
            String[] encabezados = {"CSC", "FECHA", "AGENCIA", "PRODUCTO", "TIPO TRANSACCION",
                    "VALOR", "MEDIO", "CUENTA", "DOCUMENTO", "TIPO ID", "APELLIDOS",
                    "NOMBRES", "RAZON SOCIAL", "TIPO INFORME", "MODULO", "REFERENCIA"};
            Row titulo = hoja.createRow(0);
            CellStyle cabecera = libro.createCellStyle();
            Font fuente = libro.createFont();
            fuente.setBold(true);
            cabecera.setFont(fuente);
            for (int i = 0; i < encabezados.length; i++) {
                Cell celda = titulo.createCell(i);
                celda.setCellValue(encabezados[i]);
                celda.setCellStyle(cabecera);
                hoja.setColumnWidth(i, Math.min(32, Math.max(15, encabezados[i].length() + 3)) * 256);
            }
            CellStyle fecha = libro.createCellStyle();
            fecha.setDataFormat(libro.createDataFormat().getFormat("yyyy-mm-dd"));
            CellStyle importe = libro.createCellStyle();
            importe.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            int fila = 1;
            for (TransaccionUiafDTO t : datos) {
                Row r = hoja.createRow(fila++);
                r.createCell(0).setCellValue(t.consecutivo());
                Cell f = r.createCell(1);
                f.setCellValue(java.sql.Date.valueOf(t.fecha()));
                f.setCellStyle(fecha);
                poner(r, 2, t.oficina());
                poner(r, 3, t.producto());
                poner(r, 4, t.tipoTransaccion());
                Cell v = r.createCell(5);
                v.setCellValue(t.valor().doubleValue());
                v.setCellStyle(importe);
                poner(r, 6, t.medioPago());
                poner(r, 7, t.cuenta());
                poner(r, 8, t.documento());
                poner(r, 9, t.tipoIdentificacion());
                poner(r, 10, t.apellidos());
                poner(r, 11, t.nombres());
                poner(r, 12, t.razonSocial());
                poner(r, 13, t.tipoInforme());
                poner(r, 14, t.moduloOrigen());
                poner(r, 15, t.referenciaOperacion());
            }
            hoja.createFreezePane(0, 1);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private void poner(Row fila, int indice, String valor) {
        fila.createCell(indice).setCellValue(valor == null ? "" : valor);
    }
}
