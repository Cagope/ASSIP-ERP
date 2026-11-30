package co.assip.erp.depositos.informes.certificado_saldos;

import co.assip.erp.depositos.informes.certificado_saldos.dto.*;
import co.assip.erp.general.empresas.EmpresaRepository;
import co.assip.erp.shared.referencias.catalogos.ciudad.CiudadRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CertificadoSaldosPdfService {
    private final EmpresaRepository empresas;
    private final CiudadRepository ciudades;
    private static final Locale ES = Locale.forLanguageTag("es-CO");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] generar(CertificadoSaldosResponseDTO r) {
        if (!r.pdfDisponible()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, r.advertencia());
        }
        var empresa = empresas.obtenerEmpresa();
        String ciudad = ciudades.findById(empresa.getIdCiudad())
                .orElseThrow(() -> new IllegalStateException("Ciudad institucional no configurada"))
                .getNombreCiudad();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.LETTER, 42, 42, 150, 78);
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            writer.setEncryption(r.asociado().documento().trim().getBytes(StandardCharsets.UTF_8),
                    UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8),
                    PdfWriter.ALLOW_PRINTING | PdfWriter.ALLOW_COPY | PdfWriter.ALLOW_MODIFY_CONTENTS,
                    PdfWriter.ENCRYPTION_AES_128);
            Font normal = new Font(Font.HELVETICA, 9, Font.BOLD);
            final byte[] plantilla;
            try (var recurso = getClass().getResourceAsStream("/static/certificados/mascara_certificado_c_v3.png")) {
                if (recurso == null) throw new IllegalStateException("Plantilla institucional no disponible");
                plantilla = recurso.readAllBytes();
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
                        throw new IllegalStateException("No fue posible aplicar la plantilla institucional", ex);
                    }
                }
            });
            doc.open();
            centrado(doc, "C E R T I F I C A", new Font(Font.HELVETICA, 14, Font.BOLD), 0);
            String tipo = r.asociado().tipoDocumento();
            String identificacion = "CC".equalsIgnoreCase(tipo) || "13".equals(tipo)
                    ? "cédula de ciudadanía" : "documento de identificación " + (tipo == null ? "" : tipo);
            Paragraph texto = new Paragraph("Que el señor(a) " + r.asociado().nombre().trim().toUpperCase(ES)
                    + ", identificado(a) con " + identificacion + " número: " + r.asociado().documento().trim()
                    + ", es asociado(a) de nuestra entidad Cooperativa, poseía saldo a la fecha: "
                    + r.corte().format(FECHA) + " en los siguientes conceptos:", normal);
            texto.setLeading(15);
            texto.setSpacingBefore(16);
            texto.setSpacingAfter(14);
            doc.add(texto);
            PdfPTable tabla = new PdfPTable(new float[]{4, 1.4f});
            tabla.setWidthPercentage(100);
            linea(tabla);
            var v = r.rendimientos();
            for (var i : r.depositos()) {
                if ("01".equals(i.codigoProducto().trim())) fila(tabla, concepto(i, r), i.saldo(), normal);
            }
            fila(tabla, "REVALORIZACIÓN DE APORTES", v.revalorizacion(), normal);
            for (var i : r.depositos()) {
                if (!"01".equals(i.codigoProducto().trim())) fila(tabla, concepto(i, r), i.saldo(), normal);
            }
            fila(tabla, "INTERESES AHORROS", v.interesesAhorros(), normal);
            fila(tabla, "RETENCIÓN AHORROS", v.retencionAhorros(), normal);
            for (var i : r.cdats()) {
                fila(tabla, "C.D.A.T. " + i.numero().trim() + agencia(i, r), i.saldo(), normal);
            }
            fila(tabla, "INTERESES C.D.A.T. (Pagados)", v.interesesCdatPagados(), normal);
            fila(tabla, "INTERESES C.D.A.T. (Causados)", v.interesesCdatCausados(), normal);
            fila(tabla, "RETENCIÓN C.D.A.T.", v.retencionCdat(), normal);
            fila(tabla, "SALDO CRÉDITOS", r.cartera().stream().filter(i -> !"10".equals(i.codigoProducto().trim()))
                    .map(CertificadoSaldosItemDTO::saldo).reduce(BigDecimal.ZERO, BigDecimal::add), normal);
            fila(tabla, "SALDO CUPO ROTATIVO", r.cartera().stream().filter(i -> "10".equals(i.codigoProducto().trim()))
                    .map(CertificadoSaldosItemDTO::saldo).reduce(BigDecimal.ZERO, BigDecimal::add), normal);
            fila(tabla, "INTERESES CRÉDITOS", v.interesesCartera(), normal);
            linea(tabla);
            doc.add(tabla);
            Paragraph cierre = new Paragraph("Se expide en " + ciudad.trim()
                    + ", a solicitud del interesado en la fecha : " + r.expedicion().format(FECHA), normal);
            cierre.setSpacingBefore(16);
            doc.add(cierre);
            Paragraph nota = new Paragraph("Sin firma Autógrafa Según el artículo 10 del decreto reglamentario 836 de 1991", normal);
            nota.setSpacingBefore(25);
            doc.add(nota);
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("No fue posible generar el certificado", e);
        }
    }

    private String agencia(CertificadoSaldosItemDTO i, CertificadoSaldosResponseDTO r) {
        return r.agencias().size() > 1 ? " (Ag. " + i.agencia().trim() + ")" : "";
    }

    private String concepto(CertificadoSaldosItemDTO i, CertificadoSaldosResponseDTO r) {
        return i.producto().trim().toUpperCase(ES) + " " + i.numero().trim() + agencia(i, r);
    }

    private void centrado(Document doc, String texto, Font fuente, float espacio) throws DocumentException {
        Paragraph p = new Paragraph(texto, fuente);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(espacio);
        doc.add(p);
    }

    private void linea(PdfPTable tabla) {
        PdfPCell c = new PdfPCell(new Phrase(" "));
        c.setColspan(2);
        c.setBorder(Rectangle.TOP);
        c.setFixedHeight(9);
        tabla.addCell(c);
    }

    private void fila(PdfPTable tabla, String concepto, BigDecimal valor, Font fuente) {
        if (valor == null || valor.signum() == 0) return;
        NumberFormat formato = NumberFormat.getIntegerInstance(ES);
        PdfPCell nombre = new PdfPCell(new Phrase(concepto, fuente));
        nombre.setBorder(Rectangle.NO_BORDER);
        nombre.setPaddingBottom(6);
        tabla.addCell(nombre);
        PdfPCell importe = new PdfPCell(new Phrase(formato.format(valor), fuente));
        importe.setBorder(Rectangle.NO_BORDER);
        importe.setHorizontalAlignment(Element.ALIGN_RIGHT);
        importe.setPaddingBottom(6);
        tabla.addCell(importe);
    }
}
