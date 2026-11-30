package co.assip.erp.cdat.cruce_contabilidad;

import co.assip.erp.cdat.cruce_contabilidad.dto.CdatCruceContabilidadResponseDTO;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CdatCruceContabilidadPdfService {
    private final NamedParameterJdbcTemplate jdbc;
    private static final String[] CAMPOS = {"saldo_contabilidad", "saldo_cdat", "diferencia"};
    private static final Font NORMAL = new Font(Font.HELVETICA, 10);
    private static final Font BOLD = new Font(Font.HELVETICA, 10, Font.BOLD);

    // No imprimir un resultado distinto al que se mostró al funcionario.
    public void validarResultado(CdatCruceContabilidadResponseDTO anterior, CdatCruceContabilidadResponseDTO actual) {
        if (anterior.detalle() == null || anterior.detalle().size() != actual.detalle().size()) {
            throw cambio();
        }
        for (int i = 0; i < actual.detalle().size(); i++) {
            var a = anterior.detalle().get(i);
            var b = actual.detalle().get(i);
            for (String k : new String[]{"id_agencia", "codigo_cuenta", "fecha_base_cdat", "fecha_base_contabilidad"}) {
                if (!Objects.equals(Objects.toString(a.get(k), ""), Objects.toString(b.get(k), ""))) throw cambio();
            }
            for (String k : CAMPOS) {
                Object x = a.get(k), y = b.get(k);
                if (x == null || y == null) {
                    if (x != y) throw cambio();
                } else if (new BigDecimal(x.toString()).compareTo(new BigDecimal(y.toString())) != 0) throw cambio();
            }
        }
    }

    private ResponseStatusException cambio() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "El resultado cambió. Ejecute nuevamente la verificación.");
    }

    public byte[] generar(CdatCruceContabilidadResponseDTO r, Integer idUsuario) {
        String funcionario = jdbc.queryForObject("""
            SELECT UPPER(username) || CASE
                WHEN NULLIF(TRIM(nombre_completo), '') IS NOT NULL
                THEN ' - ' || UPPER(TRIM(nombre_completo)) ELSE '' END
            FROM seguridad.usuarios WHERE id_usuario = :id
            """, Map.of("id", idUsuario), String.class);
        String momento = ZonedDateTime.now(ZoneId.of("America/Bogota"))
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        try {
            var salida = new ByteArrayOutputStream();
            var doc = new Document(PageSize.LETTER.rotate(), 32, 32, 30, 40);
            var writer = PdfWriter.getInstance(doc, salida);
            writer.setPageEvent(new PdfPageEventHelper() {
                @Override public void onEndPage(PdfWriter w, Document d) {
                    ColumnText.showTextAligned(w.getDirectContent(), Element.ALIGN_LEFT,
                        new Phrase("ASSIP ERP | Generado: " + momento, new Font(Font.HELVETICA, 8)), 32, 20, 0);
                    ColumnText.showTextAligned(w.getDirectContent(), Element.ALIGN_RIGHT,
                        new Phrase("Página " + w.getPageNumber(), new Font(Font.HELVETICA, 8)), 760, 20, 0);
                }
            });
            doc.open();
            titulo(doc, "COOPERATIVA DE AHORRO Y CRÉDITO DEL VALLE DE SAN JOSÉ", 13);
            titulo(doc, "NIT 890.201.545", 10);
            titulo(doc, "CRUCE CDAT CON CONTABILIDAD", 15);
            doc.add(new Paragraph("Fecha de corte: " + r.solicitud().fechaCorte().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), NORMAL));
            Map<String, java.util.List<Map<String,Object>>> grupos = new LinkedHashMap<>();
            for (var fila : r.detalle()) {
                grupos.computeIfAbsent(fila.get("codigo_agencia") + " - " + fila.get("nombre_agencia"), k -> new ArrayList<>()).add(fila);
            }
            for (var grupo : grupos.entrySet()) {
                var t = new PdfPTable(new float[]{12, 28, 20, 20, 20});
                t.setWidthPercentage(100);
                t.setSpacingBefore(9);
                t.setKeepTogether(true);
                var cab = new PdfPCell(new Phrase(grupo.getKey(), BOLD));
                cab.setColspan(5); cab.setPadding(5); cab.setBackgroundColor(new Color(210,232,215)); t.addCell(cab);
                for (String h : new String[]{"Cuenta", "Descripción", "Saldo contable", "Saldo de títulos", "Diferencia"}) celda(t,h,true,false);
                t.setHeaderRows(2);
                for (var fila : grupo.getValue()) {
                    celda(t, Objects.toString(fila.get("codigo_cuenta"), ""),false,false);
                    celda(t, Objects.toString(fila.get("nombre_cuenta"), ""),false,false);
                    for (String k : CAMPOS) celda(t, dinero(fila.get(k)),false,true);
                }
                total(t, "TOTAL AGENCIA", grupo.getValue());
                doc.add(t);
                var primera = grupo.getValue().get(0);
                doc.add(new Paragraph("Cierre contable: " + Objects.toString(primera.get("fecha_base_contabilidad"), "NO DISPONIBLE")
                    + " | Cierre de títulos: " + Objects.toString(primera.get("fecha_base_cdat"), "NO DISPONIBLE"), new Font(Font.HELVETICA,8)));
            }
            var t = new PdfPTable(new float[]{12,28,20,20,20});
            t.setWidthPercentage(100); t.setSpacingBefore(12);
            total(t,"TOTAL GENERAL",r.detalle()); doc.add(t);
            boolean completo = Boolean.TRUE.equals(r.resumen().get("completo"));
            boolean cuadrado = completo && r.detalle().stream().allMatch(x -> new BigDecimal(x.get("diferencia").toString()).signum()==0);
            doc.add(new Paragraph("Resultado: " + (!completo ? "VERIFICACIÓN INCOMPLETA" : cuadrado ? "CUADRADO" : "CON DIFERENCIAS"), BOLD));
            var firma = new PdfPTable(1);
            firma.setWidthPercentage(100); firma.setKeepTogether(true); firma.setSpacingBefore(12);
            var bloque = new PdfPCell(); bloque.setBorder(Rectangle.NO_BORDER);
            bloque.addElement(new Paragraph("Observaciones: __________________________________________________________________________", NORMAL));
            bloque.addElement(new Paragraph("________________________________________________________________________________________", NORMAL));
            bloque.addElement(new Paragraph(" ", NORMAL));
            bloque.addElement(new Paragraph(" ", NORMAL));
            bloque.addElement(new Paragraph("________________________________________", NORMAL));
            bloque.addElement(new Paragraph(funcionario, BOLD));
            bloque.addElement(new Paragraph("Funcionario responsable de la verificación", NORMAL));
            firma.addCell(bloque); doc.add(firma);
            doc.close(); return salida.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("No fue posible generar el PDF del cruce", e);
        }
    }

    private void titulo(Document doc, String texto, int tam) throws DocumentException {
        var p = new Paragraph(texto, new Font(Font.HELVETICA,tam,Font.BOLD));
        p.setAlignment(Element.ALIGN_CENTER); doc.add(p);
    }
    private void total(PdfPTable t, String texto, java.util.List<Map<String,Object>> filas) {
        var c = new PdfPCell(new Phrase(texto,BOLD)); c.setColspan(2); c.setPadding(5); t.addCell(c);
        for (String k : CAMPOS) {
            Object v = filas.isEmpty() || filas.stream().anyMatch(x -> x.get(k)==null) ? null : filas.stream()
                .map(x -> new BigDecimal(x.get(k).toString())).reduce(BigDecimal.ZERO,BigDecimal::add);
            celda(t,dinero(v),true,true);
        }
    }
    private String dinero(Object v) {
        if (v == null) return "SIN SALDO";
        var f = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));
        f.setMinimumFractionDigits(2); f.setMaximumFractionDigits(2);
        return f.format(new BigDecimal(v.toString()));
    }
    private void celda(PdfPTable t,String texto,boolean negrita,boolean numero) {
        var c = new PdfPCell(new Phrase(texto,negrita ? BOLD : NORMAL));
        c.setPadding(5);
        if (negrita) c.setBackgroundColor(new Color(230,239,232));
        if (numero) c.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(c);
    }
}
