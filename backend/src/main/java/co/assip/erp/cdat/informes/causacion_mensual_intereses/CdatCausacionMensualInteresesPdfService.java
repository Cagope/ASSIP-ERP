package co.assip.erp.cdat.informes.causacion_mensual_intereses;
import co.assip.erp.cdat.informes.causacion_mensual_intereses.dto.*;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
@Service
public class CdatCausacionMensualInteresesPdfService {
    public byte[] generar(CdatCausacionMensualInteresesResponseDTO r) {
        try {
            var out=new ByteArrayOutputStream();
            var doc=new Document(PageSize.A4.rotate(),24,24,30,30);
            PdfWriter.getInstance(doc,out);
            doc.open();
            doc.add(new Paragraph("COOPVALLE - CAUSACIÓN MENSUAL DE INTERESES CDAT"));
            doc.add(new Paragraph("Período: "+r.solicitud().anio()+"-"+String.format("%02d",r.solicitud().mes())));
            var t=new PdfPTable(new float[]{6,8,11,24,13,7,6,12,11,12});
            t.setWidthPercentage(100); t.setSpacingBefore(12);
            for(String h:new String[]{"Agencia","CDAT","Documento","Titular","Capital base","TNA %","Días","Interés causado","Retención","Interés neto"}) celda(t,h,true,false);
            t.setHeaderRows(1);
            for(var x:r.detalle()) {
                for(String k:new String[]{"codigo_agencia","codigo_cdat","documento","nombre_completo","saldo_base","tasa_nominal_anual","dias_causados","valor_interes","valor_retencion","valor_neto"}) {
                    Object v=x.get(k);
                    celda(t,v instanceof Number && !k.equals("dias_causados")?formato(v):java.util.Objects.toString(v,""),false,v instanceof Number);
                }
            }
            var label=new PdfPCell(new Phrase("TOTAL - CDAT: "+r.detalle().size())); label.setColspan(4); t.addCell(label);
            for(String k:new String[]{"saldo_base","","","valor_interes","valor_retencion","valor_neto"}) {
                celda(t,k.isEmpty()?"":formato(r.detalle().stream().map(x->x.get(k)==null?BigDecimal.ZERO:new BigDecimal(x.get(k).toString())).reduce(BigDecimal.ZERO,BigDecimal::add)),true,true);
            }
            doc.add(t); doc.close(); return out.toByteArray();
        } catch(Exception e) { throw new IllegalStateException("No fue posible generar el PDF",e); }
    }
    private String formato(Object v) { var f=NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO")); f.setMinimumFractionDigits(2); f.setMaximumFractionDigits(6); return f.format(v); }
    private void celda(PdfPTable t,String s,boolean h,boolean numero) {
        var c=new PdfPCell(new Phrase(s,new Font(Font.HELVETICA,8,h?Font.BOLD:Font.NORMAL))); c.setPadding(4);
        if(h)c.setBackgroundColor(new java.awt.Color(210,232,215)); if(numero)c.setHorizontalAlignment(Element.ALIGN_RIGHT); t.addCell(c);
    }
}
