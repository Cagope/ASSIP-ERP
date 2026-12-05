package co.assip.erp.cartera.gestion_cobro.informes.seguimiento_cartas;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import org.springframework.stereotype.Component;
import co.assip.erp.cartera.gestion_cobro.informes.seguimiento_cartas.dto.*;

@Component
public class SeguimientoCartasPdf {
    public byte[] generar(SeguimientoCartasResumenDTO datos, String filtros) throws Exception {
        var salida = new ByteArrayOutputStream();
        var documento = new Document(PageSize.A4.rotate(), 32, 32, 38, 38);
        PdfWriter.getInstance(documento, salida);
        documento.open();
        try {
            documento.add(new Paragraph("COOPVALLE - SEGUIMIENTO A CARTAS DE COBRO"));
            documento.add(new Paragraph(filtros));
            for (var e : datos.indicadores().entrySet()) {
                documento.add(new Paragraph(e.getKey().replace('_', ' ') + ": " + e.getValue()));
            }
            tabla(documento, "Resultados", datos.porTipo(), "tipo_gestion", "total_cartas", "creditos_gestionados");
            tabla(documento, "Por funcionario", datos.porFuncionario(), "funcionario", "total_cartas", "creditos_gestionados");
            tabla(documento, "Por agencia", datos.porAgencia(), "codigo_agencia", "nombre_agencia", "total_cartas");
            tabla(documento, "Evolucion", datos.evolucion(), "pagare", "mora_registrada", "mora_actual", "saldo_al_generar", "saldo_actual", "estado_evolucion");
            tabla(documento, "Seguimiento", datos.seguimiento(), "pagare", "tipo_gestion", "mora_actual", "etapa_actual", "estado_seguimiento", "saldo_actual");
            tabla(documento, "Detalle", datos.detalle(), "pagare", "nombre_persona", "tipo_deudor", "fecha_gestion", "tipo_gestion", "funcionario");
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
