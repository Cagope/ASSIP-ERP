package co.assip.erp.cdat.informes.consulta_cdats;

import co.assip.erp.seguridad.sesion.SecurityUtils;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.text.NumberFormat;
import java.util.Locale;
import java.awt.Color;

@Service
@RequiredArgsConstructor
public class ConsultaCdatsExtractoPdfService {
    private final ConsultaCdatsRepository repository;
    private static final Font NORMAL = new Font(Font.HELVETICA, 9);
    private static final Font BOLD = new Font(Font.HELVETICA, 9, Font.BOLD);
    public record Resultado(byte[] pdf, String descripcion) {}

    public Resultado generar(long id, LocalDate inicio, LocalDate fin) {
        if (inicio.isAfter(fin)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rango de fechas inválido");
        var cuentas = repository.buscarParaPdf(id);
        if (cuentas.size() != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "CDAT no encontrado");
        var c = cuentas.get(0);
        int agencia = ((Number)c.get("id_agencia")).intValue();
        if (!SecurityUtils.perteneceA(agencia)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        String clave = texto(c, "documento").trim();
        if (clave.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Titular sin documento");
        String titular = texto(c, "nombre_completo_apellidos");
        if (titular.isBlank()) titular = texto(c, "nombre_completo_nombres");
        var movimientos = repository.movimientosParaPdf(id, inicio, fin);
        try (var salida = new ByteArrayOutputStream();
             InputStream recurso = getClass().getResourceAsStream("/static/cdat/extracto_institucional.png")) {
            if (recurso == null) throw new IllegalStateException("Plantilla no disponible");
            Image fondo = Image.getInstance(recurso.readAllBytes());
            Document doc = new Document(PageSize.LETTER, 30, 30, 220, 120);
            PdfWriter writer = PdfWriter.getInstance(doc, salida);
            writer.setEncryption(clave.getBytes(StandardCharsets.UTF_8), UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8), PdfWriter.ALLOW_PRINTING, PdfWriter.ENCRYPTION_AES_128);
            final String nombre = titular;
            writer.setPageEvent(new PdfPageEventHelper() {
                @Override public void onEndPage(PdfWriter w, Document d) {
                    try {
                        fondo.scaleAbsolute(612, 792);
                        fondo.setAbsolutePosition(0, 0);
                        w.getDirectContentUnder().addImage(fondo);
                        PdfContentByte cb = w.getDirectContent();
                        ColumnText.showTextAligned(cb, Element.ALIGN_CENTER, new Phrase("EXTRACTO DE CDAT", new Font(Font.HELVETICA, 12, Font.BOLD)), 478, 720, 0);
                        bloque(cb, 18, 308, "Titular: " + nombre + "\nDocumento: " + clave + "\nAgencia: " + texto(c,"codigo_agencia") + " - " + texto(c,"nombre_agencia") + "\nPeríodo: " + inicio + " a " + fin);
                        bloque(cb, 342, 592, "CDAT: " + texto(c,"codigo_cdat") + "\nApertura: " + texto(c,"fecha_apertura_cdat") + "  Vence: " + texto(c,"fecha_vencimiento_cdat") + "\nCapital original: " + dinero(c.get("valor_apertura_cdat")) + "\nTasa nominal anual: " + texto(c,"tasa_nominal_anual") + "%");
                        ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT, new Phrase("Página " + w.getPageNumber(), NORMAL), 582, 114, 0);
                    } catch (Exception e) { throw new IllegalStateException(e); }
                }
            });
            doc.open();
            PdfPTable tabla = new PdfPTable(new float[]{16, 17, 33, 17, 17});
            tabla.setWidthPercentage(100);
            for (String h : new String[]{"Fecha", "Comprobante", "Descripción", "Débito", "Crédito"}) celda(tabla,h,true,false);
            tabla.setHeaderRows(1);
            Map<String, BigDecimal[]> resumen = new TreeMap<>();
            for (var m : movimientos) {
                celda(tabla,texto(m,"fecha_movimiento"),false,false);
                celda(tabla,texto(m,"tipo_comprobante") + " - " + texto(m,"numero_comprobante"),false,false);
                celda(tabla,texto(m,"descripcion_movimiento"),false,false);
                celda(tabla,dinero(m.get("valor_debito")),false,true);
                celda(tabla,dinero(m.get("valor_credito")),false,true);
                var total = resumen.computeIfAbsent(texto(m,"tipo_movimiento") + " - " + texto(m,"descripcion_movimiento"), k -> new BigDecimal[]{BigDecimal.ZERO,BigDecimal.ZERO});
                total[0] = total[0].add(numero(m.get("valor_debito")));
                total[1] = total[1].add(numero(m.get("valor_credito")));
            }
            if (movimientos.isEmpty()) { PdfPCell vacia = new PdfPCell(new Phrase("Sin movimientos en el período", NORMAL)); vacia.setColspan(5); tabla.addCell(vacia); }
            doc.add(tabla);
            if (!resumen.isEmpty()) {
                doc.add(new Paragraph("Resumen por movimiento", BOLD));
                PdfPTable r = new PdfPTable(new float[]{60,20,20}); r.setWidthPercentage(100); r.setSpacingBefore(6);
                for (String h : new String[]{"Movimiento","Débito","Crédito"}) celda(r,h,true,false);
                r.setHeaderRows(1);
                for (var e : resumen.entrySet()) { celda(r,e.getKey(),false,false); celda(r,dinero(e.getValue()[0]),false,true); celda(r,dinero(e.getValue()[1]),false,true); }
                doc.add(r);
            }
            doc.close();
            return new Resultado(salida.toByteArray(), "CDAT=" + texto(c,"codigo_cdat") + " | Agencia=" + texto(c,"codigo_agencia") + " | Documento=" + clave + " | Titular=" + titular + " | Fecha inicial=" + inicio + " | Fecha final=" + fin + " | Movimientos=" + movimientos.size());
        } catch (Exception e) { throw new IllegalStateException("No fue posible generar el extracto PDF", e); }
    }
    private static void bloque(PdfContentByte cb, float izquierda, float derecha, String contenido) throws DocumentException {
        ColumnText ct = new ColumnText(cb);
        ct.setSimpleColumn(new Phrase(contenido, NORMAL), izquierda, 598, derecha, 672, 11, Element.ALIGN_LEFT);
        if (ColumnText.hasMoreText(ct.go())) throw new IllegalStateException("Datos del encabezado exceden el espacio disponible");
    }
    private static void celda(PdfPTable t, String valor, boolean encabezado, boolean derecha) {
        PdfPCell c = new PdfPCell(new Phrase(valor, encabezado ? BOLD : NORMAL));
        c.setPadding(5); c.setBorderColor(new Color(205,215,205));
        if (encabezado) c.setBackgroundColor(new Color(190,220,173));
        if (derecha) c.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(c);
    }
    private static String texto(Map<String,Object> m, String k) { return m.get(k) == null ? "" : m.get(k).toString(); }
    private static BigDecimal numero(Object v) { return v == null ? BigDecimal.ZERO : new BigDecimal(v.toString()); }
    private static String dinero(Object v) { NumberFormat nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO")); nf.setMinimumFractionDigits(2); nf.setMaximumFractionDigits(2); return nf.format(numero(v)); }
}
