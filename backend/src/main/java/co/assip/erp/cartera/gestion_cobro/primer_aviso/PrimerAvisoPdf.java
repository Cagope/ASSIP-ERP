package co.assip.erp.cartera.gestion_cobro.primer_aviso;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.PdfPageEventHelper;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Plantilla común basada en Ccarta1: una página por destinatario. */
@Component
public class PrimerAvisoPdf {
    private static final Font NORMAL = new Font(Font.HELVETICA, 11);
    private static final Font NEGRITA = new Font(Font.HELVETICA, 11, Font.BOLD);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern(
            "d 'de' MMMM 'de' yyyy", new Locale("es", "CO"));

    public byte[] generar(Map<String, Object> credito, List<Map<String, Object>> personas,
            Map<String, Object> agencia, LocalDate hoy) throws Exception {
        return generar(credito, personas, agencia, hoy, true);
    }

    public byte[] generar(Map<String, Object> credito, List<Map<String, Object>> personas,
            Map<String, Object> agencia, LocalDate hoy, boolean iniciaConTitular) throws Exception {
        var salida = new ByteArrayOutputStream();
        var documento = new Document(PageSize.LETTER, 65, 65, 175, 85);
        PdfWriter writer = PdfWriter.getInstance(documento, salida);

        // Utiliza la máscara institucional propia de Gestión de Cobro.
        final byte[] plantilla;
        try (var entrada = new ClassPathResource(
                "static/gestion_cobro/mascara_gestion_cobro.png").getInputStream()) {
            plantilla = entrada.readAllBytes();
        }

        writer.setPageEvent(new PdfPageEventHelper() {
            @Override
            public void onEndPage(PdfWriter w, Document d) {
                try {
                    Image fondo = Image.getInstance(plantilla);
                    fondo.scaleAbsolute(d.getPageSize().getWidth(), d.getPageSize().getHeight());
                    fondo.setAbsolutePosition(0, 0);
                    w.getDirectContentUnder().addImage(fondo);
                } catch (Exception ex) {
                    throw new IllegalStateException(
                            "No fue posible aplicar la máscara institucional", ex);
                }
            }
        });
        documento.open();
        try {
            for (int i = 0; i < personas.size(); i++) {
                if (i > 0) documento.newPage();
                var persona = personas.get(i);
                var titulo = new Paragraph("PRIMER AVISO", new Font(Font.HELVETICA, 15, Font.BOLD));
                titulo.setAlignment(Element.ALIGN_CENTER);
                titulo.setSpacingAfter(14);
                documento.add(titulo);
                parrafo(documento, texto(agencia, "nombre_ciudad") + ", " + hoy.format(FECHA), NORMAL);
                parrafo(documento, "Señor(a):\n" + texto(persona, "asociado") + "\n"
                        + texto(persona, "direccion") + "\n" + texto(persona, "nombre_ciudad"), NEGRITA);
                String calidad = i == 0 && iniciaConTitular ? "DEUDOR PRINCIPAL" : "CODEUDOR";
                String vencimiento = LocalDate.parse(texto(credito, "fecha_vencimiento")).format(FECHA);
                parrafo(documento, "De la manera más atenta nos permitimos recordarle que la obligación número "
                        + texto(credito, "codigo_linea_credito") + " - " + texto(credito, "pagare")
                        + ", correspondiente a la línea de crédito " + texto(credito, "nombre_linea_credito")
                        + ", de la cual usted es " + calidad + ", se encuentra vencida desde el "
                        + vencimiento + ".", NORMAL);
                parrafo(documento, "Teniendo en cuenta lo anterior, la normatividad vigente en materia de Hábeas Data "
                        + "(Ley 1266 de 2008 y sus modificaciones) establece la obligación de informar previamente "
                        + "sobre la existencia de obligaciones en mora antes de efectuar un reporte negativo ante las "
                        + "centrales de riesgo, situación que queremos evitar. Por ello, lo invitamos a ponerse al día "
                        + "con su obligación; de lo contrario, se podrá efectuar el reporte correspondiente, previo "
                        + "cumplimiento de los requisitos legales.", NORMAL);
                parrafo(documento, "Le solicitamos tomar atenta nota y, si ya canceló el valor correspondiente, "
                        + "por favor haga caso omiso de esta comunicación.", NORMAL);
                parrafo(documento, "Cordialmente,", NORMAL);
                imagen(documento, "static/firmas/firma-jefe-cartera.png", 110, 68);
                documento.add(new Paragraph("Jefe de Cartera", NORMAL));
            }
        } finally {
            documento.close();
        }
        return salida.toByteArray();
    }

    private void imagen(Document documento, String ruta, float ancho, float alto) throws Exception {
        try (var entrada = new ClassPathResource(ruta).getInputStream()) {
            Image imagen = Image.getInstance(entrada.readAllBytes());
            imagen.scaleToFit(ancho, alto);
            documento.add(imagen);
        }
    }

    private void parrafo(Document documento, String texto, Font fuente) throws DocumentException {
        var p = new Paragraph(texto, fuente);
        p.setLeading(15);
        p.setSpacingAfter(9);
        p.setAlignment(Element.ALIGN_JUSTIFIED);
        documento.add(p);
    }

    private String texto(Map<String, Object> datos, String campo) {
        Object valor = datos.get(campo);
        return valor == null ? "" : valor.toString().trim();
    }
}
