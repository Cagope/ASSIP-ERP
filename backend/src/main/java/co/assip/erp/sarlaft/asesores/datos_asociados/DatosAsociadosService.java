package co.assip.erp.sarlaft.asesores.datos_asociados;

import lombok.RequiredArgsConstructor;
import co.assip.erp.sarlaft.asesores.datos_asociados.dto.DatosAsociadosDTO;
import co.assip.erp.sarlaft.asesores.datos_asociados.dto.AgenciaAsesoresDTO;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DatosAsociadosService {
    private final DatosAsociadosRepository repository;
    private static final String[] COLUMNAS = {
        "DOCUMENTO", "APELLIDO 1", "APELLIDO 2", "NOMBRES", "RAZON", "PERSONA",
        "AGENCIA", "EDAD", "PEPS", "OCUPACION", "VALOR SALARIO", "OTROS INGRESOS",
        "VALOR EGRESOS", "VALOR ACTIVOS", "VALOR PASIVOS", "TIPO VIVIENDA",
        "UBICACION", "DIRECCION", "CIUDAD", "ESTRATO", "ESCOLARIDAD",
        "EST. CIVIL", "CIIU", "CABEZA FAMILIA", "FEC. APERTURA", "FEC. ACTUA/ON"
    };

    public List<AgenciaAsesoresDTO> agenciasAutorizadas(List<Integer> agencias) {
        return repository.agenciasAutorizadas(agencias);
    }

    public DatosAsociadosRepository.ResumenGenero resumenGenero(LocalDate fecha, List<Integer> agencias) {
        if (fecha == null || fecha.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de corte debe ser válida y no puede ser futura.");
        }
        return repository.contarPorGenero(fecha, agencias);
    }

    public byte[] generar(LocalDate fecha, List<Integer> agencias) throws IOException {
        if (fecha == null || fecha.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de corte debe ser válida y no puede ser futura.");
        }
        var registros = repository.consultar(fecha, agencias);
        try (Workbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("DATOS ASOCIADOS");
            Row encabezado = hoja.createRow(0);
            for (int i = 0; i < COLUMNAS.length; i++) encabezado.createCell(i).setCellValue(COLUMNAS[i]);
            CellStyle encabezadoEstilo = libro.createCellStyle();
            Font negrita = libro.createFont();
            negrita.setBold(true);
            encabezadoEstilo.setFont(negrita);
            encabezadoEstilo.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            encabezadoEstilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            for (Cell celda : encabezado) celda.setCellStyle(encabezadoEstilo);
            hoja.createFreezePane(0, 1);
            CellStyle fechaEstilo = libro.createCellStyle();
            fechaEstilo.setDataFormat(libro.getCreationHelper().createDataFormat().getFormat("dd/mm/yyyy"));
            CellStyle importeEstilo = libro.createCellStyle();
            importeEstilo.setDataFormat(libro.getCreationHelper().createDataFormat().getFormat("#,##0.00"));
            int fila = 1;
            for (var registro : registros) {
                Row row = hoja.createRow(fila++);
                Object[] datos = registro.columnas();
                for (int i = 0; i < datos.length; i++) {
                    Cell celda = row.createCell(i);
                    Object valor = datos[i];
                    if (valor == null) continue;
                    if (valor instanceof BigDecimal n) { celda.setCellValue(n.doubleValue()); celda.setCellStyle(importeEstilo); }
                    else if (valor instanceof Number n) celda.setCellValue(n.doubleValue());
                    else if (valor instanceof LocalDate d) { celda.setCellValue(java.sql.Date.valueOf(d)); celda.setCellStyle(fechaEstilo); }
                    else celda.setCellValue(valor.toString());
                }
            }
            hoja.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, Math.max(0, fila - 1), 0, COLUMNAS.length - 1));
            for (int i = 0; i < COLUMNAS.length; i++) hoja.setColumnWidth(i, Math.min(9000, Math.max(3600, COLUMNAS[i].length() * 350)));
            libro.write(salida);
            return salida.toByteArray();
        }
    }
}
