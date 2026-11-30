package co.assip.erp.cdat.informes.intereses_retencion;

import co.assip.erp.cdat.informes.intereses_retencion.dto.*;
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
public class CdatInteresesRetencionPdfService {
    private static final String[] CAMPOS={"causado","pagado","retencion","reversion","neta"};
    public byte[] generar(CdatInteresesRetencionResponseDTO r) {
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
            doc.add(new Paragraph("COOPVALLE - INTERESES Y RETENCIÓN CDAT",new Font(Font.HELVETICA,15,Font.BOLD)));
            doc.add(new Paragraph(r.solicitud().desde()+" a "+r.solicitud().hasta()+" | "+(r.solicitud().idAgencia()==null?"Todas las agencias autorizadas":"Agencia seleccionada")));
            var grupos=new LinkedHashMap<Object,Map<String,Object>>();
            for(var x:r.actual()) {
                var a=grupos.computeIfAbsent(x.get("id_cuenta_cdat"),k->{var m=new LinkedHashMap<String,Object>(x);for(String c:CAMPOS)m.put(c,BigDecimal.ZERO);return m;});
                for(String c:CAMPOS)a.put(c,num(a.get(c)).add(num(x.get(c))));
            }
            var t=new PdfPTable(new float[]{7,9,12,24,6,12,12,12,12,12});t.setWidthPercentage(100);t.setSpacingBefore(12);
            for(String h:new String[]{"Agencia","CDAT","Documento","Titular","Estado","Causado","Pagado a depósitos","Retención","Reversión","Neta"}) celda(t,h,true);
            t.setHeaderRows(1);
            for(var a:grupos.values()) {for(String k:new String[]{"codigo_agencia","codigo_cdat","documento","titular","estado"})celda(t,String.valueOf(a.getOrDefault(k,"")),false);for(String k:CAMPOS)celda(t,formato(num(a.get(k))),false);}
            var total=new PdfPCell(new Phrase("TOTAL - CDAT: "+grupos.size()));total.setColspan(5);t.addCell(total);
            for(String k:CAMPOS)celda(t,formato(r.actual().stream().map(x->num(x.get(k))).reduce(BigDecimal.ZERO,BigDecimal::add)),true);
            doc.add(t);doc.close();return out.toByteArray();
        } catch(Exception e) {throw new IllegalStateException("No fue posible generar el PDF",e);}
    }
    private BigDecimal num(Object o) {return o==null?BigDecimal.ZERO:new BigDecimal(o.toString());}
    private String formato(BigDecimal n) {var f=NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));f.setMinimumFractionDigits(2);f.setMaximumFractionDigits(2);return f.format(n);}
    private void celda(PdfPTable t,String s,boolean h) {var c=new PdfPCell(new Phrase(s,new Font(Font.HELVETICA,8,h?Font.BOLD:Font.NORMAL)));c.setPadding(4);if(h)c.setBackgroundColor(new java.awt.Color(210,232,215));t.addCell(c);}
}
