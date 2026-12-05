package co.assip.erp.cartera.gestion_cobro.prejuridico;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Documentos independientes de remisión y cobro prejurídico. */
@Component
public class PrejuridicoPdf {
    private static final Font NORMAL = new Font(Font.HELVETICA, 10);
    private static final Font BOLD = new Font(Font.HELVETICA, 10, Font.BOLD);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern(
            "d 'de' MMMM 'de' yyyy", new Locale("es", "CO"));

    @Value("${assip.archivos.firmas}")
    private String directorioFirmas;

    public byte[] generar(PrejuridicoService.Emision emision) throws Exception {
        if (emision.destinatarios().isEmpty()) {
            throw new IllegalArgumentException("No hay destinatarios para imprimir.");
        }
        boolean remision = "08".equals(emision.actuacion());
        if (!remision && !"05".equals(emision.actuacion())) {
            throw new IllegalArgumentException("Actuación inválida.");
        }
        Image firma = remision ? recurso("static/firmas/firma-jefe-cartera.png")
                : firmaAbogado(emision.abogado());
        firma.scaleToFit(110, 55);
        var salida = new ByteArrayOutputStream();
        var documento = new Document(PageSize.LETTER, 65, 65, 150, 80);
        var writer = PdfWriter.getInstance(documento, salida);
        aplicarMascara(writer);
        documento.open();
        try {
            if (remision) {
                portada(documento, emision, firma);
                for (var destinatario : emision.destinatarios()) {
                    documento.newPage();
                    anexo(documento, destinatario.credito());
                }
            } else {
                boolean primera = true;
                for (var destinatario : emision.destinatarios()) {
                    if (!primera) documento.newPage();
                    carta(documento, emision, destinatario, firma);
                    primera = false;
                }
            }
        } finally {
            documento.close();
        }
        return salida.toByteArray();
    }

    private void portada(Document d, PrejuridicoService.Emision e, Image firma)
            throws Exception {
        // Espacio exclusivo de la portada: no modifica los márgenes de los anexos.
        var espacio = new Paragraph(" ", NORMAL);
        espacio.setLeading(24);
        d.add(espacio);

        var encabezado = new Paragraph("REMISIÓN DE CARTERA PARA COBRO PREJURÍDICO",
                new Font(Font.HELVETICA, 14, Font.BOLD));
        encabezado.setAlignment(Element.ALIGN_CENTER);
        encabezado.setSpacingAfter(24);
        d.add(encabezado);

        Object agencia = e.destinatarios().get(0).credito().get("agencia_carta");
        String ciudad = agencia instanceof Map<?, ?> a
                ? java.util.Objects.toString(a.get("nombre_ciudad"), "") : "";
        parrafoPortada(d, ciudad + ", " + e.corte().format(FECHA), NORMAL, 18, false);
        parrafoPortada(d, "Doctor(a):\n" + texto(e.abogado(), "nombre")
                + "\nAbogado de COOPVALLE", BOLD, 18, false);
        parrafoPortada(d, "Cordial saludo:", NORMAL, 12, false);
        parrafoPortada(d, "A continuación, nos permitimos relacionar las obligaciones crediticias que presentan saldos en mora, con el propósito de que se inicie la correspondiente gestión de cobro prejurídico.", NORMAL, 14, true);
        parrafoPortada(d, "Para tal efecto, se suministra la información de los deudores principales, codeudores, estado de las obligaciones y garantías asociadas, con corte a la fecha indicada.", NORMAL, 14, true);
        parrafoPortada(d, "Agradecemos adelantar las gestiones correspondientes, orientadas a la recuperación de la cartera, e informar oportunamente a la Cooperativa sobre los resultados obtenidos y los acuerdos de pago que se establezcan.", NORMAL, 18, true);
        parrafoPortada(d, "Cordialmente,", NORMAL, 14, false);
        d.add(firma);
        parrafoPortada(d, "JEFE DE CARTERA\nCOOPVALLE", BOLD, 0, false);
    }

    private void parrafoPortada(Document d, String texto, Font fuente,
            float espacioPosterior, boolean justificar) throws DocumentException {
        var p = new Paragraph(texto, new Font(fuente.getFamily(), 11, fuente.getStyle()));
        p.setLeading(15);
        p.setSpacingAfter(espacioPosterior);
        p.setAlignment(justificar ? Element.ALIGN_JUSTIFIED : Element.ALIGN_LEFT);
        d.add(p);
    }

    private void anexo(Document d, Map<String, Object> c) throws Exception {
        titulo(d, "RELACIÓN DE OBLIGACIONES");
        var datos = tablaAnexo(new float[]{1, 2.8f});
        encabezadoAnexo(datos, "DATOS DE LA OBLIGACIÓN");
        filaAnexo(datos, "Agencia", texto(c, "codigo_agencia") + " - " + texto(c, "nombre_agencia"), false, false);
        filaAnexo(datos, "Línea", texto(c, "codigo_linea_credito") + " - " + texto(c, "nombre_linea_credito"), false, false);
        filaAnexo(datos, "Pagaré", texto(c, "pagare"), false, false);
        filaAnexo(datos, "Fecha de vencimiento", texto(c, "fecha_vencimiento"), false, false);
        filaAnexo(datos, "Días de mora", texto(c, "dias_mora"), false, true);
        d.add(datos);

        var financiero = tablaAnexo(new float[]{2.4f, 1.4f});
        encabezadoAnexo(financiero, "ESTADO FINANCIERO");
        filaAnexo(financiero, "Valor inicial", dinero(c, "valor_desembolsado"), true, false);
        filaAnexo(financiero, "Saldo actual de capital", dinero(c, "saldo_actual"), true, false);
        filaAnexo(financiero, "Capital vencido", dinero(c, "capital_vencido"), true, false);
        filaAnexo(financiero, "Intereses corrientes", dinero(c, "interes_corriente_estimado"), true, false);
        filaAnexo(financiero, "Intereses de mora", dinero(c, "interes_moratorio_estimado"), true, false);
        filaAnexo(financiero, "Total vencido", dinero(c, "total_vencido"), true, true);
        filaAnexo(financiero, "Saldo total de la obligación", dinero(c, "total_obligacion"), true, true);
        d.add(financiero);

        var depositos = tablaAnexo(new float[]{2.4f, 1.4f});
        encabezadoAnexo(depositos, "APORTES Y AHORROS");
        filaAnexo(depositos, "Aportes", dinero(c, "aportes"), true, false);
        filaAnexo(depositos, "Ahorros", dinero(c, "ahorros"), true, false);
        d.add(depositos);
        parrafo(d, "Valores informativos, no descontados de la obligación.", NORMAL);

        var deudores = tablaAnexo(new float[]{1, 2.8f});
        encabezadoAnexo(deudores, "DEUDORES");
        personaAnexo(deudores, c, "Principal");
        for (var p : filas(c, "codeudores")) {
            personaAnexo(deudores, p, "Codeudor");
        }
        d.add(deudores);

        var garantias = filas(c, "garantias");
        if (!garantias.isEmpty()) {
            var tabla = tablaAnexo(new float[]{1, 2.8f});
            encabezadoAnexo(tabla, "GARANTÍAS");
            for (var g : garantias) {
                filaAnexo(tabla, "Propietario", texto(g, "propietario"), false, true);
                filaAnexo(tabla, "Matrícula", texto(g, "matricula"), false, false);
                filaAnexo(tabla, "Descripción", texto(g, "descripcion"), false, false);
                filaAnexo(tabla, "Ubicación", texto(g, "direccion") + " "
                        + texto(g, "barrio_vereda") + " " + texto(g, "nombre_ciudad"), false, false);
            }
            d.add(tabla);
        }
    }

    // Cuadros exclusivos del anexo de remisión; no alteran las cartas.
    private PdfPTable tablaAnexo(float[] anchos) {
        var tabla = new PdfPTable(anchos);
        tabla.setWidthPercentage(100);
        tabla.setSpacingAfter(7);
        tabla.setSplitLate(false);
        return tabla;
    }

    private void encabezadoAnexo(PdfPTable tabla, String titulo) {
        var fuente = new Font(Font.HELVETICA, 9, Font.BOLD, java.awt.Color.WHITE);
        var celda = new PdfPCell(new Phrase(titulo, fuente));
        celda.setColspan(2);
        celda.setBackgroundColor(new java.awt.Color(30, 96, 149));
        celda.setBorderColor(new java.awt.Color(30, 96, 149));
        celda.setPadding(5);
        tabla.addCell(celda);
        tabla.setHeaderRows(1);
    }

    private void filaAnexo(PdfPTable tabla, String etiqueta, String valor,
            boolean monetario, boolean destacado) {
        var fuente = new Font(Font.HELVETICA, 9, destacado ? Font.BOLD : Font.NORMAL);
        var izquierda = new PdfPCell(new Phrase(etiqueta, fuente));
        var derecha = new PdfPCell(new Phrase(valor, fuente));
        for (var celda : List.of(izquierda, derecha)) {
            celda.setPadding(3);
            celda.setBorderWidth(0.5f);
            celda.setBorderColor(new java.awt.Color(205, 215, 225));
            celda.setVerticalAlignment(Element.ALIGN_MIDDLE);
            if (destacado) {
                celda.setBackgroundColor(new java.awt.Color(230, 239, 247));
            }
        }
        derecha.setHorizontalAlignment(monetario ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        tabla.addCell(izquierda);
        tabla.addCell(derecha);
    }

    private void personaAnexo(PdfPTable tabla, Map<String, Object> p, String tipo) {
        filaAnexo(tabla, tipo, texto(p, "asociado") + " | Documento: "
                + texto(p, "documento"), false, true);
        filaAnexo(tabla, "Dirección", texto(p, "direccion") + " | "
                + texto(p, "nombre_ciudad"), false, false);
        filaAnexo(tabla, "Teléfonos", texto(p, "telefono") + " "
                + texto(p, "celular_uno") + " " + texto(p, "celular_dos"), false, false);
    }

    private void carta(Document d, PrejuridicoService.Emision e,
            PrejuridicoService.Destinatario destinatario, Image firma) throws Exception {
        var c = destinatario.credito();
        var p = destinatario.persona();
        boolean principal = "P".equals(destinatario.tipo());
        var espacio = new Paragraph(" ", NORMAL);
        espacio.setLeading(23);
        d.add(espacio);
        var encabezado = new Paragraph("COBRO PREJURÍDICO",
                new Font(Font.HELVETICA, 14, Font.BOLD));
        encabezado.setAlignment(Element.ALIGN_CENTER);
        encabezado.setSpacingAfter(15);
        d.add(encabezado);
        Object agencia = c.get("agencia_carta");
        String ciudad = agencia instanceof Map<?, ?> ag
                ? java.util.Objects.toString(ag.get("nombre_ciudad"), "") : "";
        parrafoCarta(d, ciudad + ", " + e.corte().format(FECHA), NORMAL, 9, false);
        parrafoCarta(d, "Señor(a):\n" + texto(p, "asociado") + "\n" + texto(p, "direccion")
                + "\n" + texto(p, "nombre_ciudad"), BOLD, 9, false);
        parrafoCarta(d, "Respetado(a) señor(a):", NORMAL, 7, false);
        String obligacion = texto(c, "codigo_linea_credito") + " - " + texto(c, "pagare");
        String vencimiento = java.time.LocalDate.parse(texto(c, "fecha_vencimiento")).format(FECHA);
        String inicio = "Actuando en mi calidad de abogado de cartera de COOPVALLE, me permito comunicarle que ";
        parrafoCarta(d, inicio + (principal ? "su obligación número " + obligacion
                + ", correspondiente a la línea de crédito " + texto(c, "nombre_linea_credito")
                + ", se encuentra en mora desde el " : "la obligación número " + obligacion
                + ", a cargo del asociado " + texto(c, "asociado") + ", identificado con documento No. "
                + texto(c, "documento") + ", en la cual usted se encuentra comprometido en calidad de codeudor, presenta mora desde el ")
                + vencimiento + ", con los siguientes valores:", NORMAL, 7, true);
        valores(d, c);
        var plazo = new Paragraph();
        plazo.setLeading(12.5f);
        plazo.setSpacingAfter(8);
        plazo.setAlignment(Element.ALIGN_JUSTIFIED);
        plazo.add(new Chunk((principal ? "Por lo anterior, solicito su presencia"
                : "En atención a su responsabilidad como codeudor, solicito su colaboración y presencia")
                + " en las instalaciones de la Cooperativa, a más tardar el día ", NORMAL));
        plazo.add(new Chunk(e.plazo().format(FECHA), BOLD));
        plazo.add(new Chunk(", con el propósito de establecer una alternativa "
                + (principal ? "de pago que permita normalizar su obligación."
                : "que permita normalizar la obligación."), NORMAL));
        d.add(plazo);
        parrafoCarta(d, "En caso de no obtener una respuesta favorable, la Cooperativa podrá evaluar el inicio de las acciones judiciales correspondientes para la recuperación de la obligación, "
                + (principal ? "lo cual podría generar costos adicionales conforme a la normatividad vigente." : "conforme a las responsabilidades adquiridas y a la normatividad vigente."), NORMAL, 8, true);
        parrafoCarta(d, principal ? "Esperamos contar con su colaboración y disposición para solucionar esta situación."
                : "Esperamos contar con su colaboración para solucionar esta situación.", NORMAL, 8, true);
        parrafoCarta(d, "Cordialmente,", NORMAL, 9, false);
        var firmaCarta = Image.getInstance(firma);
        firmaCarta.scaleToFit(105, 42);
        d.add(firmaCarta);
        parrafoCarta(d, texto(e.abogado(), "nombre") + "\nAbogado de Cartera\nCOOPVALLE", BOLD, 0, false);
    }

    private void parrafoCarta(Document d, String texto, Font fuente,
            float espacioPosterior, boolean justificar) throws DocumentException {
        var p = new Paragraph(texto, fuente);
        p.setLeading(12.5f);
        p.setSpacingAfter(espacioPosterior);
        p.setAlignment(justificar ? Element.ALIGN_JUSTIFIED : Element.ALIGN_LEFT);
        d.add(p);
    }

    public byte[] generarControlEntrega(PrejuridicoService.Emision e) throws Exception {
        if (!"05".equals(e.actuacion())) throw new IllegalArgumentException("Control exclusivo de cartas.");
        var salida = new ByteArrayOutputStream();
        var d = new Document(PageSize.LETTER.rotate(), 45, 45, 45, 45);
        PdfWriter.getInstance(d, salida);
        d.open();
        try {
            titulo(d, "CONTROL DE ENTREGA - COBRO PREJURÍDICO");
            parrafo(d, "Fecha: " + e.corte().format(FECHA) + " | Abogado: " + texto(e.abogado(), "nombre"), NORMAL);
            var tabla = new PdfPTable(new float[]{1, 1, 1.4f, 3, 1, 2.4f});
            tabla.setWidthPercentage(100);
            for (String h : List.of("Agencia", "Pagaré", "Documento", "Destinatario", "Tipo", "Firma de recibido")) {
                tabla.addCell(new PdfPCell(new Phrase(h, BOLD)));
            }
            tabla.setHeaderRows(1);
            for (var x : e.destinatarios()) {
                for (String v : List.of(texto(x.credito(), "codigo_agencia"), texto(x.credito(), "pagare"),
                        texto(x.persona(), "documento"), texto(x.persona(), "asociado"), x.tipo(), "")) {
                    var celda = new PdfPCell(new Phrase(v, NORMAL));
                    celda.setMinimumHeight(28);
                    tabla.addCell(celda);
                }
            }
            d.add(tabla);
        } finally { d.close(); }
        return salida.toByteArray();
    }

    private void valores(Document d, Map<String, Object> c) throws DocumentException {
        var tabla = tablaAnexo(new float[]{2.4f, 1.4f});
        tabla.setKeepTogether(true);
        tabla.setSpacingAfter(9);
        filaAnexo(tabla, "Capital vencido", dinero(c, "capital_vencido"), true, false);
        filaAnexo(tabla, "Intereses corrientes", dinero(c, "interes_corriente_estimado"), true, false);
        filaAnexo(tabla, "Intereses de mora", dinero(c, "interes_moratorio_estimado"), true, false);
        filaAnexo(tabla, "Total vencido", dinero(c, "total_vencido"), true, true);
        filaAnexo(tabla, "Saldo total de la obligación", dinero(c, "total_obligacion"), true, true);
        d.add(tabla);
    }

    private void persona(Document d, Map<String, Object> p, String tipo) throws DocumentException {
        parrafo(d, tipo + ": " + texto(p, "asociado") + " | Documento: " + texto(p, "documento")
                + "\nDirección: " + texto(p, "direccion") + " | Municipio: " + texto(p, "nombre_ciudad")
                + "\nTeléfonos: " + texto(p, "telefono") + " " + texto(p, "celular_uno") + " " + texto(p, "celular_dos"), NORMAL);
    }

    private void fecha(Document d, Map<String, Object> c, PrejuridicoService.Emision e) throws DocumentException {
        Object agencia = c.get("agencia_carta");
        String ciudad = agencia instanceof Map<?, ?> a ? java.util.Objects.toString(a.get("nombre_ciudad"), "") : "";
        parrafo(d, ciudad + ", " + e.corte().format(FECHA), NORMAL);
    }

    private void aplicarMascara(PdfWriter writer) throws Exception {
        Image fondo = recurso("static/gestion_cobro/mascara_gestion_cobro.png");
        writer.setPageEvent(new PdfPageEventHelper() {
            @Override
            public void onEndPage(PdfWriter w, Document d) {
                try {
                    fondo.scaleAbsolute(d.getPageSize().getWidth(), d.getPageSize().getHeight());
                    fondo.setAbsolutePosition(0, 0);
                    w.getDirectContentUnder().addImage(fondo);
                } catch (Exception ex) {
                    throw new IllegalStateException("No se pudo aplicar la máscara institucional.", ex);
                }
            }
        });
    }

    private Image recurso(String ruta) throws Exception {
        try (var entrada = new ClassPathResource(ruta).getInputStream()) {
            return Image.getInstance(entrada.readAllBytes());
        }
    }

    private Image firmaAbogado(Map<String, Object> abogado) throws Exception {
        String nombre = texto(abogado, "firma");
        if (!nombre.matches("ABOGADO_[a-fA-F0-9-]+\\.png")) {
            throw new IllegalArgumentException("Firma del abogado inválida o no registrada.");
        }
        Path carpeta = Path.of(directorioFirmas).toAbsolutePath().normalize().resolve("abogados");
        Path archivo = carpeta.resolve(nombre);
        if (!Files.isRegularFile(archivo)) throw new IllegalArgumentException("Archivo de firma no encontrado.");
        return Image.getInstance(Files.readAllBytes(archivo));
    }

    private void titulo(Document d, String texto) throws DocumentException {
        var p = new Paragraph(texto, new Font(Font.HELVETICA, 14, Font.BOLD));
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(12);
        d.add(p);
    }

    private void parrafo(Document d, String texto, Font fuente) throws DocumentException {
        var p = new Paragraph(texto, fuente);
        p.setLeading(11);
        p.setSpacingAfter(5);
        p.setAlignment(Element.ALIGN_JUSTIFIED);
        d.add(p);
    }

    private String texto(Map<String, Object> datos, String campo) {
        return java.util.Objects.toString(datos.get(campo), "").trim();
    }

    private String dinero(Map<String, Object> datos, String campo) {
        if (!(datos.get(campo) instanceof Number n)) {
            throw new IllegalArgumentException("Valor financiero no disponible: " + campo);
        }
        var formato = NumberFormat.getNumberInstance(new Locale("es", "CO"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return "$ " + formato.format(n);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> filas(Map<String, Object> datos, String campo) {
        return datos.get(campo) instanceof List<?> lista ? (List<Map<String, Object>>) lista : List.of();
    }
}
