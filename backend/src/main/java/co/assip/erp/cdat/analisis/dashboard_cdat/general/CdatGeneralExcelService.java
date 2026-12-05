package co.assip.erp.cdat.analisis.dashboard_cdat.general;

import co.assip.erp.cdat.analisis.dashboard_cdat.general.dto.CdatGeneralResponseDTO;
import co.assip.erp.cdat.analisis.dashboard_cdat.general.dto.CdatGeneralResponseDTO.Grupo;
import java.io.*;
import java.util.List;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class CdatGeneralExcelService {
    public byte[] generar(CdatGeneralResponseDTO r) throws IOException {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            CellStyle encabezado = libro.createCellStyle();
            Font fuente = libro.createFont();
            fuente.setBold(true);
            fuente.setColor(IndexedColors.WHITE.getIndex());
            encabezado.setFont(fuente);
            encabezado.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            encabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle numero = libro.createCellStyle();
            numero.setDataFormat(libro.createDataFormat().getFormat("#,##0.00##"));
            Sheet resumen = libro.createSheet("Resumen");
            fila(resumen, encabezado, numero, "Indicador", "Valor");
            fila(resumen, null, numero, "Agencia", r.agencia());
            fila(resumen, null, numero, "Corte", r.fechaCorte());
            fila(resumen, null, numero, "Fuente", r.fuente());
            var s = r.resumen();
            fila(resumen, null, numero, "Capital", s.capital());
            fila(resumen, null, numero, "CDAT", s.cantidad());
            fila(resumen, null, numero, "Titulares distintos", s.depositantes());
            fila(resumen, null, numero, "Tasa nominal ponderada %", s.tasaNominalPonderada());
            fila(resumen, null, numero, "Plazo promedio meses", s.plazoPromedio());
            fila(resumen, null, numero, "Valor promedio", s.valorPromedio());
            Sheet evolucion = libro.createSheet("Evolución");
            fila(evolucion, encabezado, numero, "Fecha", "Estado", "Cantidad", "Capital");
            for (var punto : r.tendencia()) {
                fila(evolucion, null, numero, punto.fecha(), punto.estado(), punto.cantidad(), punto.capital());
            }
            grupos(libro, "Agencias", r.agencias(), encabezado, numero);
            grupos(libro, "Plazos", r.plazos(), encabezado, numero);
            grupos(libro, "Tasas", r.tasas(), encabezado, numero);
            grupos(libro, "Vencimientos 30 días", r.vencimientos(), encabezado, numero);
            for (Sheet hoja : libro) {
                hoja.createFreezePane(0, 1);
                for (int i = 0; i < hoja.getRow(0).getLastCellNum(); i++) {
                    hoja.setColumnWidth(i, (i == 0 ? 38 : 28) * 256);
                }
            }
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private void grupos(Workbook libro, String nombre, List<Grupo> datos, CellStyle encabezado, CellStyle numero) {
        Sheet hoja = libro.createSheet(nombre);
        fila(hoja, encabezado, numero, "Concepto", "Cantidad", "Capital", "Tasa nominal %", "Participación %");
        for (Grupo g : datos) {
            fila(hoja, null, numero, g.concepto(), g.cantidad(), g.capital(), g.tasaNominalPonderada(), g.participacion());
        }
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
