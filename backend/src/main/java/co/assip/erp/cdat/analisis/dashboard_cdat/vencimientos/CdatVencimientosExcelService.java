package co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos;

import co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos.dto.CdatVencimientosResponseDTO;
import co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos.dto.CdatVencimientosResponseDTO.Grupo;
import java.io.*;
import java.util.List;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class CdatVencimientosExcelService {
    public byte[] generar(CdatVencimientosResponseDTO r) throws IOException {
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
            fila(resumen, null, numero, "Horizonte días", r.horizonteDias());
            fila(resumen, null, numero, "Capital total", s.capitalTotal());
            fila(resumen, null, numero, "Capital vencido", s.capitalVencido());
            fila(resumen, null, numero, "Vence hoy", s.capitalHoy());
            fila(resumen, null, numero, "Próximos 7 días (incluye hoy)", s.capital7Dias());
            fila(resumen, null, numero, "Próximos 30 días", s.capital30Dias());
            fila(resumen, null, numero, "Próximos 60 días", s.capital60Dias());
            fila(resumen, null, numero, "Próximos 90 días", s.capital90Dias());
            fila(resumen, null, numero, "Exposición 90 días %", s.participacion());
            fila(resumen, null, numero, "Capital sin fecha", s.capitalSinFecha());
            fila(resumen, null, numero, "CDAT en detalle", s.cantidad());
            fila(resumen, null, numero, "Titulares en detalle", s.depositantes());
            grupos(libro, "Horizontes", r.horizontes(), encabezado, numero);
            grupos(libro, "Agencias", r.agencias(), encabezado, numero);
            grupos(libro, "Calendario", r.mensual(), encabezado, numero);
            Sheet detalle = libro.createSheet("Certificados");
            fila(detalle, encabezado, numero, "CDAT", "Agencia", "Documento", "Titular", "Vencimiento", "Días", "Capital");
            for (var c : r.detalle()) {
                fila(detalle, null, numero, c.codigoCdat(), c.agencia(), c.documento(), c.nombreCompleto(),
                        c.fechaVencimiento(), c.diasParaVencer(), c.saldoActual());
            }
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
        fila(hoja, encabezado, numero, "Concepto", "Cantidad", "Capital", "Participación % del capital total");
        for (Grupo g : datos) {
            fila(hoja, null, numero, g.concepto(), g.cantidad(), g.capital(), g.participacion());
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
