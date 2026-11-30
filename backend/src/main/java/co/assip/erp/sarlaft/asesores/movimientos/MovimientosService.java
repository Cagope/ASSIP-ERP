package co.assip.erp.sarlaft.asesores.movimientos;

import co.assip.erp.sarlaft.asesores.movimientos.dto.*;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MovimientosService {
    private final MovimientosRepository repository;
    private static final String[] COLUMNAS = {
            "AGENCIA", "TIPO", "DOCUMENTO", "PRODUCTO", "CODIGO", "FECHA",
            "CANAL", "TIPO MOVIMIENTO", "VALOR DEBITOS", "NUM. DEBITOS",
            "VALOR CREDITOS", "NUM. CREDITOS"
    };

    public List<AgenciaMovimientosDTO> agenciasAutorizadas(List<Integer> agencias) {
        return repository.agenciasAutorizadas(agencias);
    }

    public List<MovimientoAsesorDTO> consultar(LocalDate desde, LocalDate hasta,
                                               List<Integer> agencias, BigDecimal minimo) {
        validar(desde, hasta, minimo);
        return repository.consultar(desde, hasta, agencias, minimo);
    }

    public MovimientosResumenDTO resumen(LocalDate desde, LocalDate hasta,
                                         List<Integer> agencias, BigDecimal minimo, int pagina, int tamano) {
        validar(desde, hasta, minimo);
        if (pagina < 1 || tamano < 1 || tamano > 100) throw new IllegalArgumentException("Paginación inválida.");
        return repository.resumen(desde, hasta, agencias, minimo, pagina, tamano);
    }

    public byte[] excel(LocalDate desde, LocalDate hasta, List<Integer> agencias,
                        BigDecimal minimo) throws IOException {
        var registros = consultar(desde, hasta, agencias, minimo);
        SXSSFWorkbook libro = new SXSSFWorkbook(200);
        libro.setCompressTempFiles(true);
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("MOVIMIENTOS");
            CellStyle cabecera = libro.createCellStyle();
            Font negrita = libro.createFont();
            negrita.setBold(true);
            cabecera.setFont(negrita);
            cabecera.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            cabecera.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle fecha = libro.createCellStyle();
            fecha.setDataFormat(libro.createDataFormat().getFormat("dd/mm/yyyy"));
            CellStyle moneda = libro.createCellStyle();
            moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            Row encabezado = hoja.createRow(0);
            for (int i = 0; i < COLUMNAS.length; i++) {
                Cell celda = encabezado.createCell(i);
                celda.setCellValue(COLUMNAS[i]);
                celda.setCellStyle(cabecera);
                hoja.setColumnWidth(i, (i == 7 ? 9000 : 5200));
            }
            hoja.createFreezePane(0, 1);
            int numeroFila = 1;
            for (var m : registros) {
                Row fila = hoja.createRow(numeroFila++);
                texto(fila, 0, m.agencia()); texto(fila, 1, m.tipo());
                texto(fila, 2, m.documento()); texto(fila, 3, m.producto());
                texto(fila, 4, m.codigo());
                Cell celdaFecha = fila.createCell(5);
                celdaFecha.setCellValue(java.sql.Date.valueOf(m.fecha()));
                celdaFecha.setCellStyle(fecha);
                texto(fila, 6, m.canal()); texto(fila, 7, m.tipoMovimiento());
                importe(fila, 8, m.valorDebitos(), moneda);
                fila.createCell(9).setCellValue(m.numDebitos());
                importe(fila, 10, m.valorCreditos(), moneda);
                fila.createCell(11).setCellValue(m.numCreditos());
            }
            hoja.setAutoFilter(new CellRangeAddress(0, Math.max(0, numeroFila - 1), 0, 11));
            libro.write(salida);
            return salida.toByteArray();
        } finally {
            libro.dispose();
            libro.close();
        }
    }

    private void texto(Row fila, int columna, String valor) {
        fila.createCell(columna).setCellValue(valor == null ? "" : valor);
    }

    private void importe(Row fila, int columna, BigDecimal valor, CellStyle estilo) {
        Cell celda = fila.createCell(columna);
        celda.setCellValue(valor.doubleValue());
        celda.setCellStyle(estilo);
    }

    private void validar(LocalDate desde, LocalDate hasta, BigDecimal minimo) {
        if (desde == null || hasta == null || desde.isAfter(hasta))
            throw new IllegalArgumentException("El rango de fechas es inválido.");
        if (hasta.isAfter(LocalDate.now()))
            throw new IllegalArgumentException("La fecha final no puede ser futura.");
        if (minimo == null || minimo.signum() < 0)
            throw new IllegalArgumentException("El valor mínimo debe ser mayor o igual a cero.");
    }
}
