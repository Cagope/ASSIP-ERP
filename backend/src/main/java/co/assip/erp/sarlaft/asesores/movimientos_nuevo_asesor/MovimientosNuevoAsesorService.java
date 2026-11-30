package co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor;

import co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor.dto.*;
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
public class MovimientosNuevoAsesorService {
    private final MovimientosNuevoAsesorRepository repository;
    private static final String[] COLUMNAS = {
            "TIPO_DOCUMENTO",
            "ANTIGÜEDAD_COMO_ASOCIADO (AÑOS)",
            "GENERO",
            "DOCUMENTO",
            "NOMBRES O RAZON_SOCIAL",
            "PERSONA",
            "AGENCIA_DE_CREACION_DE_CUENTA",
            "EDAD",
            "PEPS",
            "OCUPACION",
            "valor SALARIO",
            "OTROS INGRESOS",
            "valor EGRESOS",
            "valor ACTIVOS",
            "valor PASIVOS",
            "VALOR_PATRIMONIO",
            "TIPO VIVIENDA",
            "DIRECCION_RESIDENCIA",
            "CIUDAD_RESIDENCIA",
            "ESTRATO",
            "ESCOLARIDAD",
            "EST.CIVIL",
            "CIIU",
            "CABEZA FAMILIA",
            "FECHA_ULTIMA_ACTUALIZACION",
            "NUMERO_PERSONAS_A_CARGO",
            "FECHA",
            "VALOR",
            "MONEDA",
            "OFICINA",
            "PRODUCTO",
            "TIPOT",
            "MEDIO",
            "CUENTA",
            "MUNICIPIO",
            "CAJA",
            "SOPORTE",
            "TIPOMOV"
    };

    public List<AgenciaMovimientosNuevoAsesorDTO> agenciasAutorizadas(List<Integer> agencias) {
        return repository.agenciasAutorizadas(agencias);
    }

    public List<MovimientoNuevoAsesorDTO> consultar(LocalDate desde, LocalDate hasta,
                                               List<Integer> agencias, BigDecimal minimo) {
        validar(desde, hasta, minimo);
        return repository.consultar(desde, hasta, agencias, minimo);
    }

    public MovimientosNuevoAsesorResumenDTO resumen(LocalDate desde, LocalDate hasta,
                                         List<Integer> agencias, BigDecimal minimo, int pagina, int tamano) {
        validar(desde, hasta, minimo);
        if (pagina < 1 || tamano < 1 || tamano > 100) throw new IllegalArgumentException("Paginación inválida.");
        return repository.resumen(desde, hasta, agencias, minimo, pagina, tamano);
    }

    public byte[] excel(LocalDate desde, LocalDate hasta, List<Integer> agencias,
                        BigDecimal minimo) throws IOException {
        validar(desde, hasta, minimo);
        var registros = repository.consultarExcel(desde, hasta, agencias, minimo);
        SXSSFWorkbook libro = new SXSSFWorkbook(200);
        libro.setCompressTempFiles(true);
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("MOVIMIENTOS NUEVO ASESOR");
            CellStyle cabecera = libro.createCellStyle();
            Font negrita = libro.createFont();
            negrita.setBold(true);
            cabecera.setFont(negrita);
            cabecera.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            cabecera.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle fecha = libro.createCellStyle();
            fecha.setDataFormat(libro.createDataFormat().getFormat("dd/mm/yyyy"));
            CellStyle numero = libro.createCellStyle();
            numero.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            Row encabezado = hoja.createRow(0);
            for (int i = 0; i < COLUMNAS.length; i++) {
                Cell c = encabezado.createCell(i);
                c.setCellValue(COLUMNAS[i]);
                c.setCellStyle(cabecera);
                hoja.setColumnWidth(i, 5500);
            }
            hoja.createFreezePane(0, 1);
            int filaNumero = 1;
            for (var m : registros) {
                if (filaNumero > 1048575) throw new IllegalArgumentException("Se excedió el límite de filas de Excel.");
                Row fila = hoja.createRow(filaNumero++);
                Object nacimiento = m.get("fecha_nacimiento");
                Object apertura = m.get("fecha_apertura");
                java.time.LocalDate fechaMovimiento = fechaDe(m.get("fecha"));
                java.time.LocalDate nacimientoFecha = fechaDe(nacimiento);
                java.time.LocalDate aperturaFecha = fechaDe(apertura);
                String nombres = juntar(m.get("primer_apellido"), m.get("segundo_apellido"), m.get("nombres"));
                String producto = str(m.get("producto"));
                java.math.BigDecimal debito = decimal(m.get("debito"));
                java.math.BigDecimal credito = decimal(m.get("credito"));
                // Se conservan las convenciones de signo del informe financiero validado.
                boolean entrada = credito.signum() > 0 && debito.signum() == 0;
                texto(fila,0,str(m.get("tipo_documento")));
                if (aperturaFecha != null && fechaMovimiento != null && !aperturaFecha.isAfter(fechaMovimiento))
                    fila.createCell(1).setCellValue(java.time.Period.between(aperturaFecha, fechaMovimiento).getYears());
                texto(fila,2,str(m.get("codigo_genero")));
                texto(fila,3,str(m.get("documento")));
                texto(fila,4,nombres);
                texto(fila,5,str(m.get("tipo_persona")));
                // Agencia del producto, conforme a la equivalencia acordada.
                texto(fila,6,str(m.get("oficina")));
                if (nacimientoFecha != null && fechaMovimiento != null && !nacimientoFecha.isAfter(fechaMovimiento))
                    fila.createCell(7).setCellValue(java.time.Period.between(nacimientoFecha,fechaMovimiento).getYears());
                texto(fila,8,str(m.get("asociado_peps")));
                texto(fila,9,str(m.get("nombre_ocupacion")));
                valor(fila,10,m.get("valor_salario"),numero);
                valor(fila,11,m.get("otros_ingresos"),numero);
                valor(fila,12,m.get("egresos"),numero);
                valor(fila,13,m.get("total_activos"),numero);
                valor(fila,14,m.get("total_pasivos"),numero);
                if (m.get("total_activos") != null && m.get("total_pasivos") != null)
                    valor(fila,15,decimal(m.get("total_activos")).subtract(decimal(m.get("total_pasivos"))),numero);
                texto(fila,16,str(m.get("nombre_tipo_vivienda")));
                texto(fila,17,str(m.get("direccion_residencia")));
                texto(fila,18,str(m.get("ciudad_residencia")));
                texto(fila,19,str(m.get("estrato_social")));
                texto(fila,20,str(m.get("nombre_escolaridad")));
                texto(fila,21,str(m.get("nombre_estado_civil")));
                texto(fila,22,str(m.get("nombre_actividad_dian")));
                texto(fila,23,str(m.get("cabeza_familia")));
                fecha(fila,24,m.get("fecha_actualizacion"),fecha);
                // Personas a cargo: campo independiente de numero_hijos.
                valor(fila,25,m.get("numero_personas_cargo"),numero);
                fecha(fila,26,m.get("fecha"),fecha);
                valor(fila,27,debito.add(credito),numero);
                texto(fila,28,"COP");
                texto(fila,29,str(m.get("oficina")));
                texto(fila,30,producto);
                texto(fila,31,entrada ? "ENTRADAS" : "SALIDAS");
                // Medio y soporte disponibles en los movimientos fuente.
                texto(fila,32,str(m.get("medio")));
                texto(fila,33,str(m.get("codigo")));
                texto(fila,34,str(m.get("ciudad_residencia")));
                texto(fila,35,str(m.get("canal")));
                texto(fila,36,str(m.get("soporte")));
                texto(fila,37,str(m.get("tipo_movimiento")));
            }
            hoja.setAutoFilter(new CellRangeAddress(0, Math.max(0, filaNumero - 1), 0, 37));
            libro.write(salida);
            return salida.toByteArray();
        } finally {
            libro.close();
        }
    }

    private static String str(Object o) { return o == null ? "" : o.toString(); }
    private static String juntar(Object... valores) {
        StringBuilder sb = new StringBuilder();
        for (Object v : valores) if (v != null && !v.toString().isBlank()) {
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(v.toString().trim());
        }
        return sb.toString();
    }
    private static java.math.BigDecimal decimal(Object o) {
        return o == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(o.toString());
    }
    private static java.time.LocalDate fechaDe(Object o) {
        if (o instanceof java.sql.Date d) return d.toLocalDate();
        if (o instanceof java.time.LocalDate d) return d;
        if (o instanceof java.sql.Timestamp t) return t.toLocalDateTime().toLocalDate();
        return null;
    }
    private void valor(Row fila, int col, Object valor, CellStyle estilo) {
        if (valor == null) return;
        Cell c = fila.createCell(col);
        c.setCellValue(decimal(valor).doubleValue());
        c.setCellStyle(estilo);
    }
    private void fecha(Row fila, int col, Object valor, CellStyle estilo) {
        java.time.LocalDate d = fechaDe(valor);
        if (d == null) return;
        Cell c = fila.createCell(col);
        c.setCellValue(java.sql.Date.valueOf(d));
        c.setCellStyle(estilo);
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
