package co.assip.erp.cartera.gestion_cobro.informes.historial;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import org.springframework.stereotype.Component;
import co.assip.erp.cartera.gestion_cobro.informes.historial.dto.GestionesHistorialResumenDTO;

@Component
public class GestionesHistorialPdf {
    public byte[] generar(GestionesHistorialResumenDTO datos, String filtros) throws Exception {
        var salida = new ByteArrayOutputStream();
        var documento = new Document(PageSize.A4.rotate(), 32, 32, 38, 38);
        var writer = PdfWriter.getInstance(documento, salida);
        writer.setPageEvent(new PdfPageEventHelper() {
            @Override
            public void onEndPage(PdfWriter w, Document d) {
                ColumnText.showTextAligned(w.getDirectContent(), Element.ALIGN_RIGHT,
                        new Phrase("Página " + w.getPageNumber(), FontFactory.getFont(FontFactory.HELVETICA, 8)),
                        d.right(), 20, 0);
            }
        });
        documento.open();
        try {
            var normal = FontFactory.getFont(FontFactory.HELVETICA, 9);
            var negrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            documento.add(new Paragraph("COOPVALLE - HISTORIAL DE GESTIÓN DE COBRO", negrita));
            documento.add(new Paragraph(filtros, normal));
            for (var e : datos.indicadores().entrySet()) {
                documento.add(new Paragraph(e.getKey().replace('_', ' ') + ": " + e.getValue(), normal));
            }
            documento.add(new Paragraph("Detalle de gestiones (valores históricos, no acumulables)", negrita));
            var tabla = new PdfPTable(new float[]{2, 3, 4, 5, 5});
            tabla.setWidthPercentage(100);
            for (String h : new String[]{"Fecha / agencia", "Crédito", "Persona gestionada", "Gestión / registrador", "Observaciones / valores"}) {
                tabla.addCell(new Phrase(h, negrita));
            }
            tabla.setHeaderRows(1);
            tabla.setSplitLate(false);
            for (var r : datos.detalle()) {
                tabla.addCell(new Phrase(texto(r,"fecha_gestion") + " " + texto(r,"hora_gestion") + "\nAg. " + texto(r,"codigo_agencia"), normal));
                tabla.addCell(new Phrase(texto(r,"pagare") + " / " + texto(r,"nombre_linea_credito") + "\nTitular: " + texto(r,"nombre_titular") + "\n" + texto(r,"documento_titular"), normal));
                tabla.addCell(new Phrase(texto(r,"tipo_deudor") + "\n" + texto(r,"documento_gestionado") + "\n" + texto(r,"nombre_gestionado"), normal));
                tabla.addCell(new Phrase(texto(r,"tipo_gestion") + "\n" + texto(r,"resultado_gestion") + "\n" + texto(r,"funcionario") + "\nAbogado: " + texto(r,"nombre_abogado"), normal));
                tabla.addCell(new Phrase(texto(r,"observacion") + "\n" + texto(r,"observacion_adicional")
                        + "\nMora días: " + texto(r,"dias_mora") + " | Saldo inicial: " + texto(r,"saldo_inicial")
                        + "\nSaldo: " + texto(r,"saldo_actual") + " | Capital: " + texto(r,"capital_vencido")
                        + "\nInterés: " + texto(r,"intereses_corrientes") + " | Mora: " + texto(r,"intereses_moratorios")
                        + "\nContacto: " + texto(r,"nombre_persona_contactada") + " " + texto(r,"telefono_contactado")
                        + "\nPróximo contacto: " + texto(r,"fecha_proximo_contacto"), normal));
            }
            documento.add(tabla);
            documento.add(new Paragraph("Compromisos de pago registrados", negrita));
            for (var c : datos.compromisos()) {
                documento.add(new Paragraph("Pagaré: " + texto(c, "pagare")
                        + " | Persona: " + texto(c, "nombre_gestionado")
                        + " | Fecha gestión: " + texto(c, "fecha_gestion")
                        + " | Fecha compromiso: " + texto(c, "fecha_compromiso")
                        + " | Valor: " + texto(c, "valor_compromiso")
                        + " | Cumplido registrado: " + texto(c, "cumplido")
                        + " | Fecha cumplimiento: " + texto(c, "fecha_cumplimiento")
                        + " | Observaciones: " + texto(c, "observaciones"), normal));
            }
        } finally {
            documento.close();
        }
        return salida.toByteArray();
    }

    private String texto(Map<String, Object> fila, String campo) {
        Object v = fila.get(campo);
        if (v == null) return "";
        if (v instanceof java.math.BigDecimal n) {
            return java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("es-CO")).format(n);
        }
        return v.toString();
    }
}
