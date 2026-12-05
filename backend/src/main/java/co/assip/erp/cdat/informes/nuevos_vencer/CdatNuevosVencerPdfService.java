package co.assip.erp.cdat.informes.nuevos_vencer;
import co.assip.erp.cdat.informes.nuevos_vencer.dto.*;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
@Service
public class CdatNuevosVencerPdfService {
    public byte[] generar(CdatNuevosVencerResponseDTO r) {
        try {
            var out=new ByteArrayOutputStream();
            var doc=new Document(PageSize.A3.rotate(),24,24,30,30);
            PdfWriter.getInstance(doc,out);
            doc.open();
            doc.add(new Paragraph("COOPVALLE - NUEVOS O A VENCER CDAT"));
            doc.add(new Paragraph("Tipo: " + r.solicitud().tipo() + " | Desde: " + r.solicitud().desde() + " | Hasta: " + r.solicitud().hasta() + " | Incluir vencidos: " + (Boolean.TRUE.equals(r.solicitud().incluirVencidos()) ? "SI" : "NO") + " | Agencia: " + (r.solicitud().idAgencia() == null ? "TODAS AUTORIZADAS" : r.detalle().stream().findFirst().map(x -> x.get("codigo_agencia").toString()).orElse("SELECCIONADA"))));
            var t=new PdfPTable(new float[]{6,8,11,24,10,12,10,10,6,6,12,8,7,9,14,14});
            t.setWidthPercentage(100); t.setSpacingBefore(12);
            for(String h:new String[]{"Agencia","CDAT","Documento","Titular","Estado","Situación vencimiento","Apertura","Vencimiento","Meses","Días","Amortización","TNA %","Forma ahorro","Cuenta ahorro","Valor apertura","Valor informe"}) celda(t,h,true,false);
            t.setHeaderRows(1);
            for(var x:r.detalle()) {
                for(String k:new String[]{"codigo_agencia","codigo_cdat","documento","titular","descripcion_estado_cdat","situacion_vencimiento","fecha_apertura_cdat","fecha_vencimiento_cdat","plazo_meses","plazo_dias","nombre_amortizacion","tasa_nominal_anual","codigo_forma_ahorro","codigo_cuenta_ahorro","valor_apertura_cdat","valor_informe"}) {
                    Object v=x.get(k);
                    celda(t,v instanceof Number && !k.startsWith("plazo_")?formato(v):java.util.Objects.toString(v,""),false,v instanceof Number);
                }
            }
            var label=new PdfPCell(new Phrase("TOTAL - CDAT: "+r.detalle().size())); label.setColspan(14); t.addCell(label);
            for(String k:new String[]{"valor_apertura_cdat","valor_informe"}) {
                celda(t,k.isEmpty()?"":formato(r.detalle().stream().map(x->x.get(k)==null?BigDecimal.ZERO:new BigDecimal(x.get(k).toString())).reduce(BigDecimal.ZERO,BigDecimal::add)),true,true);
            }
            doc.add(t);
            doc.newPage();
            doc.add(new Paragraph("DATOS DE UBICACIÓN Y CONTACTO - " + r.solicitud().tipo()));
            var contacto = new PdfPTable(new float[]{6,8,11,22,14,22,12,12,12,25});
            contacto.setWidthPercentage(100);
            contacto.setSpacingBefore(12);
            for (String h : new String[]{"Agencia", "CDAT", "Documento", "Titular", "Municipio", "Dirección", "Teléfono", "Celular 1", "Celular 2", "Correo electrónico"}) {
                celda(contacto, h, true, false);
            }
            contacto.setHeaderRows(1);
            for (var x : r.detalle()) {
                for (String k : new String[]{"codigo_agencia", "codigo_cdat", "documento", "titular", "ciudad_residencia", "direccion_residencia", "telefono", "celular_uno", "celular_dos", "correo_personal"}) {
                    celda(contacto, java.util.Objects.toString(x.get(k), ""), false, false);
                }
            }
            doc.add(contacto);
            doc.close(); return out.toByteArray();
        } catch(Exception e) { throw new IllegalStateException("No fue posible generar el PDF",e); }
    }
    private String formato(Object v) { var f=NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO")); f.setMinimumFractionDigits(2); f.setMaximumFractionDigits(6); return f.format(v); }
    private void celda(PdfPTable t,String s,boolean h,boolean numero) {
        var c=new PdfPCell(new Phrase(s,new Font(Font.HELVETICA,8,h?Font.BOLD:Font.NORMAL))); c.setPadding(4);
        if(h)c.setBackgroundColor(new java.awt.Color(210,232,215)); if(numero)c.setHorizontalAlignment(Element.ALIGN_RIGHT); t.addCell(c);
    }
}
