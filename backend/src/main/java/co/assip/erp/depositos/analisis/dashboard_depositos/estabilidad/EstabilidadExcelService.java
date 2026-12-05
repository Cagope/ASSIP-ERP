package co.assip.erp.depositos.analisis.dashboard_depositos.estabilidad;

import co.assip.erp.depositos.analisis.dashboard_depositos.estabilidad.dto.EstabilidadResponseDTO;
import co.assip.erp.depositos.analisis.dashboard_depositos.estabilidad.dto.EstabilidadResponseDTO.Serie;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.*;
import java.util.*;

@Service
public class EstabilidadExcelService {
    public byte[] generar(EstabilidadResponseDTO r) throws IOException {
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
            Sheet resumen = libro.createSheet("Resumen");
            Sheet formas = libro.createSheet("Formas de ahorro");
            Sheet mensual = libro.createSheet("Evolución mensual");
            Sheet diario = libro.createSheet("Evolución diaria");
            fila(resumen, null, numero, "Agencias", r.agencia());
            fila(resumen, null, numero, "Desde", r.fechaInicial(), "Hasta", r.fechaFinal());
            fila(resumen, null, numero, "Forma", r.codigoForma());
            fila(resumen, null, numero, "Entradas y salidas: movimientos de cuentas, no flujo externo de efectivo");
            Object[] titulos = {"Código", "Nombre", "Días", "Inicial", "Final", "Promedio",
                    "Mínimo", "Máximo", "Desviación", "Volatilidad %", "Estabilidad %",
                    "Variación", "Crecimiento %", "Entradas", "Salidas", "Mayor caída %", "Meses disminución"};
            fila(resumen, encabezado, numero, titulos);
            fila(formas, encabezado, numero, titulos);
            fila(mensual, encabezado, numero, "Código", "Nombre", "Corte", "Inicial", "Final",
                    "Entradas", "Salidas", "Variación", "Variación %", "Movimientos");
            fila(diario, encabezado, numero, "Código", "Nombre", "Fecha", "Saldo",
                    "Entradas", "Salidas", "Movimientos");
            for (Serie s : r.grupos()) indicadores(resumen, numero, s);
            for (Serie s : r.formas()) indicadores(formas, numero, s);
            Map<String, Serie> series = new LinkedHashMap<>();
            for (Serie s : r.grupos()) series.put(s.codigo(), s);
            for (Serie s : r.formas()) series.put(s.codigo(), s);
            for (Serie s : series.values()) {
                for (var m : s.mensual()) {
                    fila(mensual, null, numero, s.codigo(), s.nombre(), m.fecha(), m.inicial(),
                            m.saldo(), m.entradas(), m.salidas(), m.variacion(),
                            m.variacionPorcentaje(), m.movimientos());
                }
                for (var d : s.diario()) {
                    fila(diario, null, numero, s.codigo(), s.nombre(), d.fecha(), d.saldo(),
                            d.entradas(), d.salidas(), d.movimientos());
                }
            }
            for (Sheet hoja : libro) {
                int columnas = hoja == resumen || hoja == formas ? titulos.length : hoja == mensual ? 10 : 7;
                hoja.createFreezePane(0, hoja == resumen ? 5 : 1);
                for (int i = 0; i < columnas; i++) hoja.setColumnWidth(i, (i == 1 ? 40 : 23) * 256);
            }
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private void indicadores(Sheet hoja, CellStyle numero, Serie s) {
        fila(hoja, null, numero, s.codigo(), s.nombre(), s.dias(), s.saldoInicial(), s.saldoFinal(),
                s.promedio(), s.minimo(), s.maximo(), s.desviacion(), s.volatilidad(), s.estabilidad(),
                s.variacion(), s.crecimiento(), s.entradas(), s.salidas(), s.mayorCaidaMensual(), s.mesesDisminucion());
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
