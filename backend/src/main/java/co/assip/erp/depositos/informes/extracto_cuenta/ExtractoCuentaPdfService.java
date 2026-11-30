package co.assip.erp.depositos.informes.extracto_cuenta;

import co.assip.erp.depositos.informes.extracto_cuenta.dto.ExtractoCuentaMovimientoDTO;
import co.assip.erp.depositos.informes.extracto_cuenta.dto.ExtractoCuentaResponseDTO;
import co.assip.erp.depositos.informes.extracto_cuenta.dto.ExtractoCuentaResumenDTO;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.lowagie.text.pdf.draw.LineSeparator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import co.assip.erp.shared.pdf.AssipPdf;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class ExtractoCuentaPdfService {

    private static final String OWNER_PASSWORD = "ASSIP-ERP";
    private static final String LOGO_PATH = "/static/logo/LOGO_EMPRESA.PNG";

    private static final DecimalFormat MONEY =
            new DecimalFormat("#,##0.00");

    private static final DateTimeFormatter DFH =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public ResponseEntity<byte[]> generarPdfResponse(
            ExtractoCuentaResponseDTO dto,
            String inicio,
            String fin
    ) {

        byte[] pdf =
                generarPdf(dto, inicio, fin);

        String codigoCuenta =
                dto.getResumen().getCodigoCuenta() == null
                        ? "cuenta"
                        : dto.getResumen().getCodigoCuenta().trim();

        HttpHeaders headers =
                new HttpHeaders();

        headers.setContentType(
                MediaType.APPLICATION_PDF
        );

        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("extracto_cuenta_" + codigoCuenta + ".pdf")
                        .build()
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdf);
    }

    public byte[] generarPdf(ExtractoCuentaResponseDTO dto, String inicio, String fin) {
        var r = dto.getResumen();
        String clave = nvl(r.getDocumento()).trim();
        if (clave.isEmpty()) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT, "Titular sin documento");
        try (var baos = new ByteArrayOutputStream();
             var recurso = getClass().getResourceAsStream("/static/depositos/extracto_institucional.png")) {
            if (recurso == null) throw new IllegalStateException("Plantilla no disponible");
            Image fondo = Image.getInstance(recurso.readAllBytes());
            Document document = new Document(PageSize.LETTER, 30, 30, 220, 120);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setEncryption(clave.getBytes(java.nio.charset.StandardCharsets.UTF_8), java.util.UUID.randomUUID().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8), PdfWriter.ALLOW_PRINTING, PdfWriter.ENCRYPTION_AES_128);
            Font normal = new Font(Font.HELVETICA, 9);
            Font bold = new Font(Font.HELVETICA, 9, Font.BOLD);
            writer.setPageEvent(new PdfPageEventHelper() {
                @Override public void onEndPage(PdfWriter w, Document d) {
                    try {
                        fondo.scaleAbsolute(612, 792);
                        fondo.setAbsolutePosition(0, 0);
                        w.getDirectContentUnder().addImage(fondo);
                        var cb = w.getDirectContent();
                        ColumnText.showTextAligned(cb, Element.ALIGN_CENTER, new Phrase("EXTRACTO DE DEPÓSITOS", new Font(Font.HELVETICA, 11, Font.BOLD)), 478, 720, 0);
                        bloque(cb, 18, 308, "Titular: " + nvl(r.getNombreCompleto()) + "\nDocumento: " + clave + "\nAgencia: " + nvl(r.getNombreAgencia()) + "\nPeríodo: " + inicio + " a " + fin, normal);
                        bloque(cb, 342, 592, "Cuenta: " + nvl(r.getCodigoCuenta()) + "\nForma: " + nvl(r.getCodigoForma()) + " - " + nvl(r.getNombreForma()) + "\nSaldo inicial: " + money(r.getSaldoInicial()) + "\nSaldo final: " + money(r.getSaldoFinal()), normal);
                        ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT, new Phrase("Página " + w.getPageNumber(), normal), 582, 114, 0);
                    } catch (Exception e) { throw new IllegalStateException(e); }
                }
            });
            document.open();
            PdfPTable resumen = new PdfPTable(4);
            resumen.setWidthPercentage(100);
            add(resumen, "Saldo inicial", money(r.getSaldoInicial()), bold, normal);
            add(resumen, "Débitos", money(r.getTotalDebitos()), bold, normal);
            add(resumen, "Créditos", money(r.getTotalCreditos()), bold, normal);
            add(resumen, "Saldo final", money(r.getSaldoFinal()), bold, normal);
            document.add(resumen);
            var tabla = tablaMovimientos(dto, new Font(Font.HELVETICA, 7), new Font(Font.HELVETICA, 7, Font.BOLD));
            tabla.setHeaderRows(1);
            tabla.setSpacingBefore(8);
            document.add(tabla);
            document.close();
            return baos.toByteArray();
        } catch (Exception e) { throw new IllegalStateException("No fue posible generar el extracto PDF", e); }
    }

    private static void bloque(PdfContentByte cb, float izquierda, float derecha, String contenido, Font font) throws DocumentException {
        ColumnText ct = new ColumnText(cb);
        ct.setSimpleColumn(new Phrase(contenido, font), izquierda, 598, derecha, 672, 11, Element.ALIGN_LEFT);
        if (ColumnText.hasMoreText(ct.go())) throw new IllegalStateException("Datos del encabezado exceden el espacio disponible");
    }

    private PdfPTable tablaMovimientos(
            ExtractoCuentaResponseDTO dto,
            Font td,
            Font th
    ) {

        PdfPTable t =
                new PdfPTable(new float[]{
                        1.3f,
                        0.8f,
                        2.8f,
                        0.8f,
                        1.1f,
                        1.3f,
                        1.3f,
                        1.3f
                });

        t.setWidthPercentage(100);

        header(t, "Fecha", th);
        header(t, "Tipo", th);
        header(t, "Concepto", th);
        header(t, "T.C.", th);
        header(t, "Núm. Comp.", th);
        header(t, "Débito", th);
        header(t, "Crédito", th);
        header(t, "Saldo", th);

        if (dto.getMovimientos() == null || dto.getMovimientos().isEmpty()) {

            PdfPCell c =
                    new PdfPCell(new Phrase("Sin movimientos", td));

            c.setColspan(8);
            c.setPadding(5);

            t.addCell(c);

            return t;
        }

        for (ExtractoCuentaMovimientoDTO m : dto.getMovimientos()) {

            cell(t, nvl(m.getFechaMovimiento()), td, Element.ALIGN_LEFT);
            cell(t, nvl(m.getTipoMovimiento()), td, Element.ALIGN_LEFT);
            cell(t, nvl(m.getDescripcionMovimiento()), td, Element.ALIGN_LEFT);
            cell(t, nvl(m.getTipoComprobante()), td, Element.ALIGN_LEFT);
            cell(t, nvl(m.getNumeroComprobante()), td, Element.ALIGN_LEFT);
            cell(t, money(m.getDebito()), td, Element.ALIGN_RIGHT);
            cell(t, money(m.getCredito()), td, Element.ALIGN_RIGHT);
            cell(t, money(m.getSaldo()), td, Element.ALIGN_RIGHT);
        }

        return t;
    }

    private void add(
            PdfPTable t,
            String k,
            Object v,
            Font fk,
            Font fv
    ) {

        PdfPCell c1 =
                new PdfPCell(new Phrase(k, fk));

        c1.setBorder(Rectangle.NO_BORDER);
        c1.setPadding(4);

        PdfPCell c2 =
                new PdfPCell(new Phrase(nvl(v), fv));

        c2.setBorder(Rectangle.NO_BORDER);
        c2.setPadding(4);

        t.addCell(c1);
        t.addCell(c2);
    }

    private void header(
            PdfPTable t,
            String text,
            Font f
    ) {

        PdfPCell c =
                new PdfPCell(new Phrase(text, f));

        c.setPadding(4);
        c.setHorizontalAlignment(Element.ALIGN_CENTER);

        t.addCell(c);
    }

    private void cell(
            PdfPTable t,
            String text,
            Font f,
            int align
    ) {

        PdfPCell c =
                new PdfPCell(new Phrase(nvl(text), f));

        c.setPadding(4);
        c.setHorizontalAlignment(align);

        t.addCell(c);
    }

    private String money(
            BigDecimal v
    ) {
        return AssipPdf.importeExtractoDepositos(v);
    }

    private String nvl(
            Object v
    ) {
        return v == null
                ? ""
                : String.valueOf(v);
    }

    private Image loadLogo() {

        try (InputStream is = getClass().getResourceAsStream(LOGO_PATH)) {

            if (is == null) {
                return null;
            }

            return Image.getInstance(
                    is.readAllBytes()
            );

        } catch (Exception e) {
            return null;
        }
    }

    private static class FooterEvent extends PdfPageEventHelper {

        private final Font footerFont =
                new Font(Font.HELVETICA, 8, Font.NORMAL);

        private final String fechaGeneracion =
                LocalDateTime.now().format(DFH);

        @Override
        public void onEndPage(
                PdfWriter writer,
                Document document
        ) {

            float y =
                    document.bottom() - 18;

            ColumnText.showTextAligned(
                    writer.getDirectContent(),
                    Element.ALIGN_CENTER,
                    new Phrase(
                            "Página " + writer.getPageNumber(),
                            footerFont
                    ),
                    (document.right() + document.left()) / 2,
                    y,
                    0
            );

            ColumnText.showTextAligned(
                    writer.getDirectContent(),
                    Element.ALIGN_RIGHT,
                    new Phrase(
                            "Extracto de cuenta – ASSIP ERP | " + fechaGeneracion,
                            footerFont
                    ),
                    document.right(),
                    y,
                    0
            );
        }
    }
}