package co.assip.erp.cdat.informes.por_tipo_movimiento;

import co.assip.erp.cdat.informes.por_tipo_movimiento.dto.*;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.Map;
import java.util.LinkedHashMap;
import java.text.NumberFormat;
import java.util.Locale;

@Service
public class CdatPorTipoMovimientoPdfService {
    private static final String[] CAMPOS={"debitos","creditos","neto"};
    public byte[] generar(CdatPorTipoMovimientoResponseDTO r) {
        try {
            var out=new ByteArrayOutputStream();
            var doc=new Document(PageSize.A4.rotate(),24,24,30,30);
            var writer=PdfWriter.getInstance(doc,out);
            writer.setPageEvent(new PdfPageEventHelper() {
                @Override public void onEndPage(PdfWriter w,Document d) {
                    ColumnText.showTextAligned(w.getDirectContent(),Element.ALIGN_RIGHT,new Phrase("Página "+w.getPageNumber(),new Font(Font.HELVETICA,8)),810,15,0);
                }
            });
            doc.open();
            doc.add(new Paragraph("COOPVALLE - POR TIPO DE MOVIMIENTO CDAT",new Font(Font.HELVETICA,15,Font.BOLD)));
            doc.add(new Paragraph("Tipo de movimiento: " + r.solicitud().tipoMovimiento()));
            doc.add(new Paragraph(r.solicitud().desde()+" a "+r.solicitud().hasta()+" | "+(r.solicitud().idAgencia()==null?"Todas las agencias autorizadas":"Agencia seleccionada")));
            var t = new PdfPTable(new float[]{7,10,9,12,20,7,18,7,10,12,12});
            t.setWidthPercentage(100);
            t.setSpacingBefore(12);
            for (String h : new String[]{"Agencia","Fecha","CDAT","Documento","Titular","Código","Movimiento","Tipo","Comprobante","Débito","Crédito"}) celda(t,h,true);
            t.setHeaderRows(1);
            for (var x : r.actual()) {
                for (String k : new String[]{"codigo_agencia","fecha","codigo_cdat","documento","titular","tipo_movimiento","descripcion_movimiento","tipo_comprobante","numero_comprobante"})
                    celda(t,java.util.Objects.toString(x.get(k),""),false);
                for (String k : new String[]{"debitos","creditos"}) celda(t,formato(num(x.get(k))),false);
            }
            var total = new PdfPCell(new Phrase("TOTAL - Movimientos: " + r.actual().size()));
            total.setColspan(9);
            t.addCell(total);
            for (String k : new String[]{"debitos","creditos"}) celda(t,formato(r.actual().stream().map(x->num(x.get(k))).reduce(BigDecimal.ZERO,BigDecimal::add)),true);
            doc.add(t);doc.close();return out.toByteArray();
        } catch(Exception e) {throw new IllegalStateException("No fue posible generar el PDF",e);}
    }
    private BigDecimal num(Object o) {return o==null?BigDecimal.ZERO:new BigDecimal(o.toString());}
    private String formato(BigDecimal n) {var f=NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));f.setMinimumFractionDigits(2);f.setMaximumFractionDigits(2);return f.format(n);}
    private void celda(PdfPTable t,String s,boolean h) {var c=new PdfPCell(new Phrase(s,new Font(Font.HELVETICA,8,h?Font.BOLD:Font.NORMAL)));c.setPadding(4);if(h)c.setBackgroundColor(new java.awt.Color(210,232,215));t.addCell(c);}
}
