package co.assip.erp.cartera.gestion_cobro.tercer_aviso;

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

/** Plantilla común basada en Ccarta1: una carta por destinatario. */
@Component
public class TercerAvisoPdf {
    private static final Font NORMAL = new Font(Font.HELVETICA, 10);
    private static final Font NEGRITA = new Font(Font.HELVETICA, 10, Font.BOLD);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern(
            "d 'de' MMMM 'de' yyyy", new Locale("es", "CO"));

    public record Carta(Map<String, Object> credito, Map<String, Object> persona, Map<String, Object> agencia) {}

    public byte[] generar(Map<String, Object> credito, List<Map<String, Object>> personas,
            Map<String, Object> agencia, LocalDate hoy, LocalDate plazo) throws Exception {
        return generarBloque(personas.stream().map(p -> new Carta(credito, p, agencia)).toList(), hoy, plazo);
    }

    public byte[] generarBloque(List<Carta> cartas, LocalDate hoy, LocalDate plazo) throws Exception {
        var salida = new ByteArrayOutputStream();
        var documento = new Document(PageSize.LETTER, 65, 65, 150, 80);
        PdfWriter writer = PdfWriter.getInstance(documento, salida);

        // Utiliza la máscara institucional propia de Gestión de Cobro.
        final byte[] plantilla;
        try (var entrada = new ClassPathResource(
                "static/gestion_cobro/mascara_gestion_cobro.png").getInputStream()) {
            plantilla = entrada.readAllBytes();
        }

        final Image fondo = Image.getInstance(plantilla);
        final Image firma;
        try (var entrada = new ClassPathResource("static/firmas/firma-gerente.png").getInputStream()) {
            firma = Image.getInstance(entrada.readAllBytes());
            firma.scaleToFit(110, 68);
        }
        writer.setPageEvent(new PdfPageEventHelper() {
            @Override
            public void onEndPage(PdfWriter w, Document d) {
                try {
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
            for (int i = 0; i < cartas.size(); i++) {
                if (i > 0) documento.newPage();
                var credito = cartas.get(i).credito();
                var agencia = cartas.get(i).agencia();
                var persona = cartas.get(i).persona();
                var titulo = new Paragraph("TERCER AVISO", new Font(Font.HELVETICA, 15, Font.BOLD));
                titulo.setAlignment(Element.ALIGN_CENTER);
                titulo.setSpacingAfter(14);
                documento.add(titulo);
                parrafo(documento, texto(agencia, "nombre_ciudad") + ", " + hoy.format(FECHA), NORMAL);
                parrafo(documento, "Señor(a):\n" + texto(persona, "asociado") + "\n"
                        + texto(persona, "direccion") + "\n" + texto(persona, "nombre_ciudad"), NEGRITA);
                String vencimiento = LocalDate.parse(texto(credito, "fecha_vencimiento")).format(FECHA);
                if (credito.get("subtotal_estimado") == null) {
                    throw new IllegalArgumentException("No se pudo calcular capital e intereses.");
                }
                var formato = java.text.NumberFormat.getNumberInstance(new Locale("es", "CO"));
                formato.setMinimumFractionDigits(2);
                formato.setMaximumFractionDigits(2);
                parrafo(documento, "Respetado(a) señor(a):", NORMAL);
                boolean titular = java.util.Objects.equals(persona.get("id_datos_personal"), credito.get("id_datos_personal"));
                String obligacion = texto(credito, "codigo_linea_credito") + " - " + texto(credito, "pagare");
                String deuda = " se encuentra en mora desde el " + vencimiento
                        + ", por un valor de $ " + formato.format(credito.get("subtotal_estimado"))
                        + ", correspondiente a capital e intereses.";
                if (titular) {
                    parrafo(documento, "Muy comedidamente nos permitimos comunicarle que su obligación número "
                            + obligacion + ", correspondiente a la línea de crédito "
                            + texto(credito, "nombre_linea_credito") + "," + deuda, NORMAL);
                    parrafo(documento, "Teniendo en cuenta que esta situación ha sido informada mediante comunicaciones anteriores y que la obligación continúa en mora, solicitamos su valiosa colaboración para superar esta dificultad.", NORMAL);
                } else {
                    parrafo(documento, "Muy comedidamente nos permitimos comunicarle que la obligación número "
                            + obligacion + ", a cargo del asociado " + texto(credito, "asociado")
                            + ", identificado con cédula de ciudadanía No. " + texto(credito, "documento")
                            + ", en la cual está comprometida su responsabilidad en calidad de codeudor," + deuda, NORMAL);
                    parrafo(documento, "Esta situación ha sido informada al deudor, sin obtener una respuesta positiva; por tal razón, solicitamos su valiosa colaboración para superar esta dificultad.", NORMAL);
                }
                parrafo(documento, (titular ? "De conformidad" : "Teniendo en cuenta lo anterior y de conformidad")
                        + " con la normatividad vigente en materia de Hábeas Data (Ley 1266 de 2008 y sus modificaciones), le informamos que la persistencia de la mora podrá dar lugar al reporte o actualización de la información ante las centrales de riesgo, previo cumplimiento de los requisitos legales aplicables.", NORMAL);
                parrafo(documento, "Por otra parte, con el mayor agrado lo atenderemos a más tardar el día "
                        + plazo.format(FECHA) + ", con el propósito de buscar la mejor alternativa de solución.", NORMAL);
                parrafo(documento, "Cordialmente,", NORMAL);
                documento.add(firma);
                documento.add(new Paragraph("GERENTE", NORMAL));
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
        p.setLeading(12);
        p.setSpacingAfter(6);
        p.setAlignment(Element.ALIGN_JUSTIFIED);
        documento.add(p);
    }

    private String texto(Map<String, Object> datos, String campo) {
        Object valor = datos.get(campo);
        return valor == null ? "" : valor.toString().trim();
    }
}
