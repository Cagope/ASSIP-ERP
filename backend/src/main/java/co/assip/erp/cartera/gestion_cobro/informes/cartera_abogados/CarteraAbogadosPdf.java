package co.assip.erp.cartera.gestion_cobro.informes.cartera_abogados;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import org.springframework.stereotype.Component;
import co.assip.erp.cartera.gestion_cobro.informes.cartera_abogados.dto.*;

@Component
public class CarteraAbogadosPdf {
    public byte[] generar(CarteraAbogadosResumenDTO datos, String filtros) throws Exception {
        var salida = new ByteArrayOutputStream();
        var documento = new Document(PageSize.A4.rotate(), 32, 32, 38, 38);
        PdfWriter.getInstance(documento, salida);
        documento.open();
        try {
            documento.add(new Paragraph("COOPVALLE - CARTERA REMITIDA A ABOGADOS"));
            documento.add(new Paragraph(filtros));
            for (var e : datos.indicadores().entrySet()) {
                documento.add(new Paragraph(e.getKey().replace('_', ' ') + ": " + e.getValue()));
            }
            tabla(documento, "Por abogado", datos.porAbogado(), "nombre_abogado", "creditos_remitidos", "saldo_al_remitir", "saldo_actual", "capital_recuperado", "total_recaudado");
            tabla(documento, "Por agencia", datos.porAgencia(), "codigo_agencia", "creditos_remitidos", "saldo_al_remitir", "saldo_actual");
            tabla(documento, "Recuperacion", datos.recuperacion(), "pagare", "capital_recuperado", "intereses", "intereses_mora", "seguros", "aportes", "otros_conceptos", "total_recaudado", "porcentaje_recuperacion");
            tabla(documento, "Seguimiento", datos.seguimiento(), "pagare", "mora_al_remitir", "mora_actual", "dias_desde_remision", "estado_evolucion");
            tabla(documento, "Detalle", datos.detalle(), "pagare", "nombre_persona", "nombre_abogado", "fecha_remision", "saldo_al_remitir", "saldo_actual");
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
