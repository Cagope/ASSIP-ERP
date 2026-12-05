package co.assip.erp.depositos.analisis.dashboard_depositos.costo_financiero;

import co.assip.erp.depositos.analisis.dashboard_depositos.costo_financiero.dto.CostoFinancieroResponseDTO;
import co.assip.erp.depositos.analisis.dashboard_depositos.costo_financiero.dto.CostoFinancieroResponseDTO.Indicador;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.*;
import java.util.*;

@Service
public class CostoFinancieroExcelService {
    public byte[] generar(CostoFinancieroResponseDTO r) throws IOException {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            CellStyle encabezado = libro.createCellStyle();
            Font fuente = libro.createFont();
            fuente.setBold(true);
            fuente.setColor(IndexedColors.WHITE.getIndex());
            encabezado.setFont(fuente);
            encabezado.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            encabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle numero = libro.createCellStyle();
            numero.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            CellStyle tasa = libro.createCellStyle();
            tasa.setDataFormat(libro.createDataFormat().getFormat("0.0000"));
            Sheet resumen = libro.createSheet("Resumen");
            Sheet mensual = libro.createSheet("Evolución mensual");
            Sheet formas = libro.createSheet("Formas de ahorro");
            Sheet detalle = libro.createSheet("Detalle mensual");
            fila(resumen, null, numero, "Agencias", r.agencia());
            fila(resumen, null, numero, "Desde", r.fechaInicial(), "Hasta", r.fechaFinal());
            fila(resumen, null, numero, "Forma", r.codigoForma());
            fila(resumen, null, numero, "Costo anualizado simple: base 365 días; fuente Depósitos");
            Object[] titulos = {"Código", "Nombre", "Desde", "Hasta", "Días",
                    "Saldo promedio", "Intereses 005", "Retención 556", "Costo anualizado %",
                    "Costo por millón", "Participación en costo del período %"};
            for (Sheet hoja : libro) {
                fila(hoja, encabezado, numero, titulos);
                hoja.createFreezePane(0, hoja == resumen ? 5 : 1);
                for (int i = 0; i < titulos.length; i++) {
                    hoja.setColumnWidth(i, (i == 1 || i == 10 ? 40 : 24) * 256);
                }
            }
            indicador(resumen, numero, tasa, r.resumen());
            for (Indicador i : r.mensual()) indicador(mensual, numero, tasa, i);
            for (Indicador i : r.formas()) indicador(formas, numero, tasa, i);
            for (Indicador i : r.detalleMensual()) indicador(detalle, numero, tasa, i);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private void indicador(Sheet hoja, CellStyle numero, CellStyle tasa, Indicador i) {
        fila(hoja, null, numero, i.codigo(), i.nombre(), i.desde(), i.hasta(), i.dias(),
                i.saldoPromedio(), i.intereses(), i.retencion(), i.costoAnualizado(),
                i.costoPorMillon(), i.participacionCosto());
        Row ultima = hoja.getRow(hoja.getLastRowNum());
        ultima.getCell(8).setCellStyle(tasa);
        ultima.getCell(10).setCellStyle(tasa);
    }

    private void fila(Sheet hoja, CellStyle encabezado, CellStyle numero, Object... valores) {
        Row fila = hoja.createRow(hoja.getPhysicalNumberOfRows());
        for (int i = 0; i < valores.length; i++) {
            Cell celda = fila.createCell(i);
            Object valor = valores[i];
            if (valor instanceof Number n) {
                celda.setCellValue(n.doubleValue());
                if (valor instanceof java.math.BigDecimal) celda.setCellStyle(numero);
            } else if (valor != null) {
                celda.setCellValue(valor.toString());
            }
            if (encabezado != null) celda.setCellStyle(encabezado);
        }
    }
}
