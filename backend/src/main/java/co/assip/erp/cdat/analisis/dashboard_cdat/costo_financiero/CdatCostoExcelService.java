package co.assip.erp.cdat.analisis.dashboard_cdat.costo_financiero;

import co.assip.erp.cdat.analisis.dashboard_cdat.costo_financiero.dto.CdatCostoResponseDTO;
import co.assip.erp.cdat.analisis.dashboard_cdat.costo_financiero.dto.CdatCostoResponseDTO.Periodo;
import java.io.*;
import java.math.BigDecimal;
import java.util.List;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class CdatCostoExcelService {
    public byte[] generar(CdatCostoResponseDTO datos) throws IOException {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            hoja(libro, "Evolución", datos.periodos());
            hoja(libro, "Agencias", datos.agencias());
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private void hoja(Workbook libro, String nombre, List<Periodo> filas) {
        Sheet hoja = libro.createSheet(nombre);
        String[] titulos = {"Agencia", "Corte", "Capital", "Capital promedio", "Tasa nominal %",
                "Intereses", "Costo mensual %", "Costo anualizado %", "Fuente / estado"};
        Row encabezado = hoja.createRow(0);
        Font fuente = libro.createFont();
        fuente.setBold(true);
        CellStyle estilo = libro.createCellStyle();
        estilo.setFont(fuente);
        for (int i = 0; i < titulos.length; i++) {
            Cell celda = encabezado.createCell(i);
            celda.setCellValue(titulos[i]);
            celda.setCellStyle(estilo);
        }
        CellStyle numero = libro.createCellStyle();
        numero.setDataFormat(libro.createDataFormat().getFormat("#,##0.0000"));
        int n = 1;
        for (Periodo f : filas) {
            Row r = hoja.createRow(n++);
            r.createCell(0).setCellValue(f.agencia());
            r.createCell(1).setCellValue(f.fecha().toString());
            BigDecimal[] valores = {f.capital(), f.capitalPromedio(), f.tasaNominal(), f.intereses(),
                    f.costoMensual(), f.costoAnualizado()};
            for (int i = 0; i < valores.length; i++) {
                Cell c = r.createCell(i + 2);
                if (valores[i] == null) c.setCellValue("S/D");
                else {
                    c.setCellValue(valores[i].doubleValue());
                    c.setCellStyle(numero);
                }
            }
            r.createCell(8).setCellValue(f.fuente());
        }
        hoja.createFreezePane(0, 1);
        for (int i = 0; i < titulos.length; i++) hoja.autoSizeColumn(i);
    }
}
