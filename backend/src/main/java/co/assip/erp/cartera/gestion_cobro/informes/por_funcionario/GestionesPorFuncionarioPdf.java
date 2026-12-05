package co.assip.erp.cartera.gestion_cobro.informes.por_funcionario;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import org.springframework.stereotype.Component;
import co.assip.erp.cartera.gestion_cobro.informes.por_funcionario.dto.GestionesPorFuncionarioResumenDTO;

@Component
public class GestionesPorFuncionarioPdf {
    public byte[] generar(GestionesPorFuncionarioResumenDTO datos, String filtros) throws Exception {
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
            documento.add(new Paragraph("COOPVALLE - GESTIONES DE COBRO POR FUNCIONARIO", negrita));
            documento.add(new Paragraph(filtros, normal));
            for (var e : datos.indicadores().entrySet()) {
                documento.add(new Paragraph(e.getKey().replace('_', ' ') + ": " + e.getValue(), normal));
            }
            documento.add(new Paragraph("Resumen por funcionario", negrita));
            var funcionarios = new PdfPTable(6);
            funcionarios.setWidthPercentage(100);
            for (String h : new String[]{"Funcionario", "Gestiones", "Créditos", "Personas", "Contactos", "Compromisos"}) {
                funcionarios.addCell(new Phrase(h, negrita));
            }
            funcionarios.setHeaderRows(1);
            for (var r : datos.porFuncionario()) {
                for (String k : new String[]{"funcionario", "total_gestiones", "creditos_gestionados", "personas_gestionadas", "contactos_efectivos", "compromisos_pago"}) {
                    funcionarios.addCell(new Phrase(texto(r, k), normal));
                }
            }
            documento.add(funcionarios);
            documento.add(new Paragraph("Resumen por agencia y gestión", negrita));
            var resumen = new PdfPTable(6);
            resumen.setWidthPercentage(100);
            for (String h : new String[]{"Funcionario", "Agencia", "Gestión", "Total", "Titulares", "Codeudores"}) {
                resumen.addCell(new Phrase(h, negrita));
            }
            resumen.setHeaderRows(1);
            for (var r : datos.porAgenciaGestion()) {
                for (String k : new String[]{"funcionario", "codigo_agencia", "tipo_gestion", "total_gestiones", "gestiones_titulares", "gestiones_codeudores"}) {
                    resumen.addCell(new Phrase(texto(r, k), normal));
                }
            }
            documento.add(resumen);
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
                        + "\nPróximo contacto: " + texto(r,"fecha_proximo_contacto")
                        + "\nCompromisos: " + texto(r,"compromisos_pago") + " | Valor: " + texto(r,"valor_compromisos"), normal));
            }
            documento.add(tabla);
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
