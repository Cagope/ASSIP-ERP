package co.assip.erp.cartera.gestion_cobro.informes.resultados_llamadas;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import org.springframework.stereotype.Component;
import co.assip.erp.cartera.gestion_cobro.informes.resultados_llamadas.dto.*;

@Component
public class ResultadosLlamadasPdf {
    public byte[] generar(ResultadosLlamadasResumenDTO datos, String filtros) throws Exception {
        var salida = new ByteArrayOutputStream();
        var documento = new Document(PageSize.A4.rotate(), 32, 32, 38, 38);
        PdfWriter.getInstance(documento, salida);
        documento.open();
        try {
            documento.add(new Paragraph("COOPVALLE - RESULTADOS Y SEGUIMIENTO DE LLAMADAS"));
            documento.add(new Paragraph(filtros));
            for (var e : datos.indicadores().entrySet()) {
                documento.add(new Paragraph(e.getKey().replace('_', ' ') + ": " + e.getValue()));
            }
            tabla(documento, "Resultados", datos.porResultado(), "resultado", "total_llamadas", "contactos_efectivos", "efectividad");
            tabla(documento, "Por funcionario", datos.porFuncionario(), "funcionario", "total_llamadas", "contactos_efectivos", "efectividad");
            tabla(documento, "Por agencia", datos.porAgencia(), "codigo_agencia", "nombre_agencia", "total_llamadas", "efectividad");
            tabla(documento, "Detalle", datos.detalle(), "pagare", "nombre_persona", "fecha_gestion", "resultado", "funcionario", "observacion");
            tabla(documento, "Seguimiento", datos.seguimiento(), "pagare", "nombre_persona", "fecha_seguimiento", "motivo_seguimiento", "prioridad");
            tabla(documento, "Compromisos", datos.compromisos(), "pagare", "nombre_persona", "fecha_compromiso", "valor_compromiso", "total_pagado", "valor_pendiente", "estado_compromiso");
        } finally {
            documento.close();
        }
        return salida.toByteArray();
    }

    private void tabla(Document d, String titulo, java.util.List<Map<String, Object>> filas, String... campos) throws DocumentException {
        d.add(new Paragraph(titulo));
        if (filas.isEmpty()) {
            d.add(new Paragraph("Sin registros"));
            return;
        }
        var t = new PdfPTable(campos.length);
        t.setWidthPercentage(100);
        t.setHeaderRows(1);
        var fuente = FontFactory.getFont(FontFactory.HELVETICA, 8);
        for (String campo : campos) t.addCell(new Phrase(campo.replace('_', ' '), fuente));
        for (var fila : filas) {
            for (String campo : campos) t.addCell(new Phrase(java.util.Objects.toString(fila.get(campo), ""), fuente));
        }
        d.add(t);
    }
}
