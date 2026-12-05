package co.assip.erp.cartera.gestion_cobro.segundo_aviso;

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

/** Plantilla común basada en Ccarta1: una carta por obligación. */
@Component
public class SegundoAvisoPdf {
    private static final Font NORMAL = new Font(Font.HELVETICA, 10);
    private static final Font NEGRITA = new Font(Font.HELVETICA, 10, Font.BOLD);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern(
            "d 'de' MMMM 'de' yyyy", new Locale("es", "CO"));

    public record Carta(Map<String, Object> credito, Map<String, Object> agencia) {}

    public byte[] generar(Map<String, Object> credito, List<Map<String, Object>> personas,
            Map<String, Object> agencia, LocalDate hoy) throws Exception {
        return generarBloque(List.of(new Carta(credito, agencia)), hoy);
    }

    public byte[] generarBloque(List<Carta> cartas, LocalDate hoy) throws Exception {
        var salida = new ByteArrayOutputStream();
        var documento = new Document(PageSize.LETTER, 65, 65, 172, 80);
        PdfWriter writer = PdfWriter.getInstance(documento, salida);

        // Utiliza la máscara institucional propia de Gestión de Cobro.
        final byte[] plantilla;
        try (var entrada = new ClassPathResource(
                "static/gestion_cobro/mascara_gestion_cobro.png").getInputStream()) {
            plantilla = entrada.readAllBytes();
        }

        final Image fondo = Image.getInstance(plantilla);
        final Image firma;
        try (var entrada = new ClassPathResource("static/firmas/firma-jefe-cartera.png").getInputStream()) {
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
                var persona = credito;
                var titulo = new Paragraph("SEGUNDO AVISO", new Font(Font.HELVETICA, 15, Font.BOLD));
                titulo.setAlignment(Element.ALIGN_CENTER);
                titulo.setSpacingAfter(14);
                documento.add(titulo);
                parrafo(documento, texto(agencia, "nombre_ciudad") + ", " + hoy.format(FECHA), NORMAL);
                parrafo(documento, "Señor(a):\n" + texto(persona, "asociado") + "\n"
                        + texto(persona, "direccion") + "\n" + texto(persona, "nombre_ciudad"), NEGRITA);
                var nombres = new java.util.LinkedHashSet<String>();
                if (credito.get("codeudores") instanceof List<?> lista) {
                    for (Object item : lista) {
                        if (item instanceof Map<?, ?> datos
                                && !java.util.Objects.equals(datos.get("id_datos_personal"), credito.get("id_datos_personal"))) {
                            String nombre = java.util.Objects.toString(datos.get("asociado"), "").trim();
                            if (!nombre.isEmpty()) nombres.add(nombre);
                        }
                    }
                }
                if (!nombres.isEmpty()) {
                    parrafo(documento, "CODEUDORES:\n" + String.join("\n", nombres), NEGRITA);
                }
                String vencimiento = LocalDate.parse(texto(credito, "fecha_vencimiento")).format(FECHA);
                if (credito.get("subtotal_estimado") == null) {
                    throw new IllegalArgumentException("No se pudo calcular capital e intereses.");
                }
                var formato = java.text.NumberFormat.getNumberInstance(new Locale("es", "CO"));
                formato.setMinimumFractionDigits(2);
                formato.setMaximumFractionDigits(2);
                parrafo(documento, "Nuevamente nos permitimos recordarle que su obligación número "
                        + texto(credito, "codigo_linea_credito") + " - " + texto(credito, "pagare")
                        + ", correspondiente a la línea de crédito " + texto(credito, "nombre_linea_credito")
                        + ", se encuentra vencida desde el " + vencimiento
                        + ", presentando un valor pendiente por concepto de capital e intereses de $ "
                        + formato.format(credito.get("subtotal_estimado")) + ".", NORMAL);
                parrafo(documento, "Por lo anterior, le solicitamos acercarse a nuestras oficinas para realizar el pago correspondiente y normalizar el estado de la obligación.", NORMAL);
                parrafo(documento, "De conformidad con la normatividad vigente en materia de Hábeas Data (Ley 1266 de 2008 y sus modificaciones), le informamos que la persistencia de la mora podrá dar lugar al reporte o actualización de la información ante las centrales de riesgo, previo cumplimiento de los requisitos legales aplicables.", NORMAL);
                parrafo(documento, "En caso de presentar dificultades para el cumplimiento de este compromiso, lo invitamos a comunicarse con nuestra oficina de Cartera, donde estaremos dispuestos a evaluar alternativas que permitan normalizar la obligación.", NORMAL);
                parrafo(documento, "Le solicitamos tomar atenta nota y, si ya canceló el valor correspondiente, "
                        + "por favor haga caso omiso de esta comunicación.", NORMAL);
                parrafo(documento, "Cordialmente,", NORMAL);
                documento.add(firma);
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
