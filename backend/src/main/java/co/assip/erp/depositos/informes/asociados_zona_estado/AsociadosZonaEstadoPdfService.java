package co.assip.erp.depositos.informes.asociados_zona_estado;

import co.assip.erp.depositos.informes.asociados_zona_estado.dto.*;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.util.Objects;

@Service
public class AsociadosZonaEstadoPdfService {
    private static final Font NORMAL = new Font(Font.HELVETICA, 9);
    private static final Font BOLD = new Font(Font.HELVETICA, 9, Font.BOLD);

    private void grupo(PdfPTable t, String texto) {
        PdfPCell c = new PdfPCell(new Phrase(texto, BOLD));
        c.setColspan(3); c.setPadding(5); t.addCell(c);
    }
    public byte[] generar(AsociadosZonaEstadoResponseDTO r) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document d = new Document(PageSize.LETTER, 36, 36, 48, 40);
            PdfWriter w = PdfWriter.getInstance(d, out);
            w.setPageEvent(new PdfPageEventHelper() {
                @Override public void onEndPage(PdfWriter writer, Document doc) {
                    ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                        new Phrase("ASSIP ERP | Página " + writer.getPageNumber(), NORMAL), doc.right(), 22, 0);
                }
            });
            d.open();
            Paragraph titulo = new Paragraph("COOPVALLE\nLISTADO DE ASOCIADOS CON APORTES SOCIALES\nESTADO: " + r.estado() + " | " + r.fecha(), BOLD);
            titulo.setAlignment(Element.ALIGN_CENTER); titulo.setSpacingAfter(12); d.add(titulo);
            PdfPTable t = new PdfPTable(new float[]{1.2f, 1.5f, 4f});
            t.setWidthPercentage(100); t.setHeaderRows(1);
            for (String h : new String[]{"CUENTA", "DOCUMENTO", "ASOCIADO"}) t.addCell(new Phrase(h, BOLD));
            String a = null, z = null, s = null;
            int na = 0, nz = 0, ns = 0;
            for (var x : r.detalle()) {
                boolean ca = !Objects.equals(a, x.codigoAgencia());
                boolean cz = ca || !Objects.equals(z, x.zona());
                boolean cs = cz || !Objects.equals(s, x.subzona());
                if (cs && s != null) { grupo(t, "TOTAL SUBZONA: " + ns); ns = 0; }
                if (cz && z != null) { grupo(t, "TOTAL ZONA: " + nz); nz = 0; }
                if (ca && a != null) { grupo(t, "TOTAL AGENCIA: " + na); na = 0; }
                if (ca) grupo(t, "AGENCIA: " + x.codigoAgencia() + " - " + x.agencia());
                if (cz) grupo(t, "ZONA: " + x.zona());
                if (cs) grupo(t, "SUBZONA: " + x.subzona());
                a = x.codigoAgencia(); z = x.zona(); s = x.subzona();
                for (String v : new String[]{x.cuenta(), x.documento(), x.nombre()}) t.addCell(new Phrase(v == null ? "" : v, NORMAL));
                na++; nz++; ns++;
            }
            if (s != null) { grupo(t, "TOTAL SUBZONA: " + ns); grupo(t, "TOTAL ZONA: " + nz); grupo(t, "TOTAL AGENCIA: " + na); }
            grupo(t, "TOTAL CUENTAS: " + r.resumen().cuentas() + " | ASOCIADOS: " + r.resumen().asociados());
            d.add(t); d.close(); return out.toByteArray();
        } catch (Exception ex) { throw new IllegalStateException("No se pudo generar el PDF", ex); }
    }
}
