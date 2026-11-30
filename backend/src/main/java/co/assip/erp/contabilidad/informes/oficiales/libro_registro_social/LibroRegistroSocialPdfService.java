package co.assip.erp.contabilidad.informes.libro_registro_social;
import co.assip.erp.contabilidad.informes.libro_registro_social.dto.*;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import co.assip.erp.shared.pdf.AssipPdf;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.awt.Color;
import org.springframework.core.io.ClassPathResource;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
@Service
public class LibroRegistroSocialPdfService {
    private static final Font NORMAL=new Font(Font.COURIER,8);
    private static final Font BOLD=new Font(Font.COURIER,8,Font.BOLD);
    private static final DateTimeFormatter FECHA=DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final float MARGEN_OFICIAL_SUPERIOR=95f;
    private static final Color VERDE = new Color(20, 83, 45);
    private static final Font INSTITUCIONAL = new Font(Font.HELVETICA, 11, Font.BOLD);
    private static final Font TITULO = new Font(Font.HELVETICA, 14, Font.BOLD);
    private static final Font META = new Font(Font.HELVETICA, 9);
    private static final Font COLUMNA = new Font(Font.HELVETICA, 8, Font.BOLD, Color.WHITE);

    private static PdfPCell encabezadoColumna(String texto) {
        PdfPCell c = new PdfPCell(new Phrase(texto, COLUMNA));
        c.setBackgroundColor(VERDE);
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(5);
        return c;
    }

    // Encabezado institucional repetido únicamente en la modalidad PRUEBA.
    private static class EncabezadoPrueba extends PdfPageEventHelper {
        private final LibroRegistroSocialResponseDTO resultado;
        private final Image logo;
        private final String generacion = fecha(LocalDate.now(java.time.ZoneId.of("America/Bogota")));
        private PdfTemplate totalPaginas;

        EncabezadoPrueba(LibroRegistroSocialResponseDTO resultado) throws Exception {
            this.resultado = resultado;
            try (var in = new ClassPathResource("static/logo/logo-print.png").getInputStream()) {
                logo = Image.getInstance(in.readAllBytes());
            }
            logo.scaleToFit(125, 38);
        }

        @Override
        public void onOpenDocument(PdfWriter writer, Document doc) {
            totalPaginas = writer.getDirectContent().createTemplate(40, 12);
        }

        @Override
        public void onEndPage(PdfWriter writer, Document doc) {
            PdfContentByte cb = writer.getDirectContent();
            float superior = doc.getPageSize().getHeight();
            float centro = (doc.left() + doc.right()) / 2;
            try {
                logo.setAbsolutePosition(doc.left(), superior - 54);
                cb.addImage(logo);
            } catch (DocumentException e) {
                throw new IllegalStateException("No fue posible imprimir el logotipo", e);
            }
            float centroEmpresa = (doc.left() + 140 + doc.right()) / 2;
            texto(cb, "COOPERATIVA DE AHORRO Y CRÉDITO DEL VALLE DE SAN JOSÉ", INSTITUCIONAL, centroEmpresa, superior - 29, Element.ALIGN_CENTER);
            texto(cb, "NIT: 890201545", META, centroEmpresa, superior - 43, Element.ALIGN_CENTER);
            cb.saveState();
            cb.setColorStroke(VERDE);
            cb.setLineWidth(1.5f);
            cb.moveTo(doc.left(), superior - 62);
            cb.lineTo(doc.right(), superior - 62);
            cb.stroke();
            cb.restoreState();
            texto(cb, "LIBRO DE REGISTRO SOCIAL", TITULO, centro, superior - 80, Element.ALIGN_CENTER);
            texto(cb, "AÑO " + resultado.ano(), INSTITUCIONAL, centro, superior - 95, Element.ALIGN_CENTER);
            String agencia = "00".equals(resultado.codigoAgencia()) ? "CONSOLIDADO INSTITUCIONAL" : resultado.codigoAgencia() + " - " + resultado.nombreAgencia();
            texto(cb, agencia, META, centro, superior - 108, Element.ALIGN_CENTER);
            texto(cb, "IMPRESIÓN DE PRUEBA", META, centro, superior - 121, Element.ALIGN_CENTER);
            texto(cb, "Corte: 31/12/" + resultado.ano(), META, doc.left(), superior - 137, Element.ALIGN_LEFT);
            texto(cb, "Generado: " + generacion, META, centro, superior - 137, Element.ALIGN_CENTER);
            texto(cb, "Página " + writer.getPageNumber() + " de", META, doc.right() - 30, superior - 137, Element.ALIGN_RIGHT);
            cb.addTemplate(totalPaginas, doc.right() - 25, superior - 137);
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document doc) {
            texto(totalPaginas, String.valueOf(writer.getPageNumber() - 1), META, 0, 0, Element.ALIGN_LEFT);
        }

        private static void texto(PdfContentByte cb, String valor, Font fuente, float x, float y, int alineacion) {
            ColumnText.showTextAligned(cb, alineacion, new Phrase(valor, fuente), x, y, 0);
        }
    }
    private static String fecha(LocalDate f){return f==null?"":f.format(FECHA);}
    private static PdfPCell celda(String s,boolean bold,int align){
        PdfPCell c=new PdfPCell(new Phrase(s==null?"":s,bold?BOLD:NORMAL));
        c.setBorder(Rectangle.NO_BORDER); c.setPadding(3); c.setHorizontalAlignment(align); return c;
    }
    public byte[] generar(LibroRegistroSocialResponseDTO r,String formato){
        boolean oficial="OFICIAL".equalsIgnoreCase(formato);
        if(!oficial && !"PRUEBA".equalsIgnoreCase(formato)) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Seleccione PRUEBA u OFICIAL");
        try(ByteArrayOutputStream out=new ByteArrayOutputStream()){
            Document d = new Document(PageSize.LETTER.rotate(), 40, 40,
                    oficial ? MARGEN_OFICIAL_SUPERIOR : 150, 45);
            PdfWriter w = PdfWriter.getInstance(d, out);
            if (!oficial) {
                w.setPageEvent(new EncabezadoPrueba(r));
            }
            d.open();
            if (oficial) {
                Paragraph titulo = new Paragraph("LIBRO REGISTRO SOCIAL PARA EL AÑO " + r.ano(), BOLD);
                titulo.setAlignment(Element.ALIGN_CENTER);
                d.add(titulo);
            }
            PdfPTable t=new PdfPTable(new float[]{3.4f,1.3f,2.5f,1.2f,1.2f,1.7f});t.setWidthPercentage(100);t.setHeaderRows(1);t.setSplitLate(false);
            for(String h:new String[]{"NOMBRE DEL ASOCIADO","DOCUMENTO","DOMICILIO","FECHA ING.","FECHA RET.","VALOR DEL SALDO"})t.addCell(oficial ? celda(h,true,Element.ALIGN_LEFT) : encabezadoColumna(h));
            for(var x:r.detalle()){
                for(String s:new String[]{x.nombre(),x.documento(),x.domicilio(),fecha(x.fechaIngreso()),fecha(x.fechaRetiro())})t.addCell(celda(s,false,Element.ALIGN_LEFT));
                t.addCell(celda(AssipPdf.dinero(x.saldo()),false,Element.ALIGN_RIGHT));
            }
            PdfPCell total=celda("TOTALES: "+r.resumen().registros(),true,Element.ALIGN_LEFT);total.setColspan(5);t.addCell(total);t.addCell(celda(AssipPdf.dinero(r.resumen().saldoTotal()),true,Element.ALIGN_RIGHT));
            d.add(t);d.close();return out.toByteArray();
        }catch(Exception e){throw new IllegalStateException("No fue posible generar el Libro de Registro Social",e);}
    }
}
