package co.assip.erp.depositos.informes.tac.saldos;
import co.assip.erp.depositos.informes.tac.saldos.dto.*;
import java.util.*;
import java.time.*;
import java.math.*;
import lombok.RequiredArgsConstructor;
import co.assip.erp.general.empresas.EmpresaRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
@Service
@RequiredArgsConstructor
public class SaldosTacExcelService {
    private final EmpresaRepository empresas;
    public byte[] generar(SaldosTacResponseDTO r) {
        try(var w=new XSSFWorkbook();var out=new ByteArrayOutputStream()) {
            CellStyle encabezado = w.createCellStyle();
            Font font = w.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            encabezado.setFont(font);
            encabezado.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
            encabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle moneda = w.createCellStyle();
            moneda.setDataFormat(w.createDataFormat().getFormat("#,##0.00;[Red](#,##0.00)"));
            CellStyle total = w.createCellStyle();
            Font negrita = w.createFont();
            negrita.setBold(true);
            total.setFont(negrita);
            total.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
            total.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle totalMoneda = w.createCellStyle();
            totalMoneda.cloneStyleFrom(total);
            totalMoneda.setDataFormat(moneda.getDataFormat());
            var empresa = empresas.obtenerEmpresa();
            Sheet resumen = w.createSheet("RESUMEN");
            Sheet detalle = w.createSheet("DETALLE");
            for (Sheet s : List.of(resumen, detalle)) {
                int ultima = s == resumen ? 6 : 8;
                texto(s.createRow(0), 0, empresa.getRazonSocial());
                s.addMergedRegion(new CellRangeAddress(0,0,0,ultima));
                texto(s.createRow(1), 0, "NIT: " + empresa.getDocumentoEmpresa());
                texto(s.createRow(2), 0, "T.A.C. - SALDOS A UNA FECHA");
                s.addMergedRegion(new CellRangeAddress(2,2,0,ultima));
                texto(s.createRow(3), 0, "Fecha de corte: " + r.fechaCorte().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            }
            cabecera(resumen.createRow(5), encabezado, "AGENCIA", "CTAS. CORTO", "CORTO PLAZO", "CTAS. LARGO", "LARGO PLAZO", "TOTAL CTAS.", "SALDO TOTAL");
            int n = 6;
            for (var g : r.grupos()) {
                filaResumen(resumen.createRow(n++), g.agencia().codigo()+" - "+g.agencia().nombre(), g.resumen(), moneda);
            }
            Row fin = resumen.createRow(n);
            filaResumen(fin, "TOTAL GENERAL", r.resumen(), totalMoneda);
            destacar(fin, total, totalMoneda, 2,4,6);
            resumen.createFreezePane(0,6);
            anchos(resumen, 48,16,23,16,23,16,23);
            cabecera(detalle.createRow(5), encabezado, "AGENCIA", "CUENTA", "DOCUMENTO", "TITULAR", "ESTADO ACTUAL", "PLAZO (MESES)", "CORTO PLAZO", "LARGO PLAZO", "SALDO TOTAL");
            n = 6;
            for (var g : r.grupos()) {
                for (var d : g.detalle()) {
                    Row row = detalle.createRow(n++);
                    texto(row,0,d.agencia()); texto(row,1,d.cuenta()); texto(row,2,d.documento());
                    texto(row,3,d.titular()); texto(row,4,d.estado()); row.createCell(5).setCellValue(d.plazo());
                    numero(row,6,d.corto(),moneda); numero(row,7,d.largo(),moneda); numero(row,8,d.corto().add(d.largo()),moneda);
                }
                subtotal(detalle.createRow(n++), "SUBTOTAL " + g.agencia().codigo() + " - " + g.agencia().nombre(), g.resumen(), total, totalMoneda);
            }
            subtotal(detalle.createRow(n), "TOTAL GENERAL", r.resumen(), total, totalMoneda);
            detalle.createFreezePane(0,6);
            anchos(detalle,18,16,19,52,18,18,22,22,22);
            w.write(out);return out.toByteArray();
        }catch(java.io.IOException e){throw new IllegalStateException("No fue posible generar Excel TAC",e);}
    }
    private void texto(Row r,int i,String v){r.createCell(i).setCellValue(v==null?"":v);}
    private void numero(Row r,int i,BigDecimal v,CellStyle estilo){Cell c=r.createCell(i);c.setCellValue(v.doubleValue());c.setCellStyle(estilo);}
    private void cabecera(Row row, CellStyle estilo, String... titulos) {
        for (int i=0;i<titulos.length;i++) { texto(row,i,titulos[i]); row.getCell(i).setCellStyle(estilo); }
    }
    private void anchos(Sheet s, int... anchos) {
        for (int i=0;i<anchos.length;i++) s.setColumnWidth(i,anchos[i]*256);
    }
    private void filaResumen(Row row, String nombre, SaldosTacResumenDTO r, CellStyle moneda) {
        texto(row,0,nombre); row.createCell(1).setCellValue(r.cuentasCorto()); numero(row,2,r.saldoCorto(),moneda);
        row.createCell(3).setCellValue(r.cuentasLargo()); numero(row,4,r.saldoLargo(),moneda);
        row.createCell(5).setCellValue(r.totalCuentas()); numero(row,6,r.saldoTotal(),moneda);
    }
    private void destacar(Row row, CellStyle total, CellStyle moneda, int... columnas) {
        for (Cell c : row) c.setCellStyle(java.util.Arrays.stream(columnas).anyMatch(i -> i == c.getColumnIndex()) ? moneda : total);
    }
    private void subtotal(Row row, String nombre, SaldosTacResumenDTO r, CellStyle total, CellStyle moneda) {
        texto(row,0,nombre + " (" + r.totalCuentas() + " CUENTAS)");
        for (int i=1;i<6;i++) texto(row,i,"");
        row.getSheet().addMergedRegion(new CellRangeAddress(row.getRowNum(),row.getRowNum(),0,5));
        numero(row,6,r.saldoCorto(),moneda); numero(row,7,r.saldoLargo(),moneda); numero(row,8,r.saldoTotal(),moneda);
        destacar(row,total,moneda,6,7,8);
    }
}
