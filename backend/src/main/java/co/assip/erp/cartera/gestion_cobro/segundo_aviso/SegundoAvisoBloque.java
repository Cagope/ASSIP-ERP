package co.assip.erp.cartera.gestion_cobro.segundo_aviso;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SegundoAvisoBloque {
    private final SegundoAvisoRepository repository;
    private final SegundoAvisoService service;
    private final SegundoAvisoPdf pdf;

    public record Resultado(int creditos, int cantidad,
            SegundoAvisoService.ArchivoCarta cartas, SegundoAvisoService.ArchivoCarta control) {}

    private record Destino(Map<String, Object> credito, Map<String, Object> persona,
            boolean titular) {}

    private String texto(Map<String, Object> datos, String campo) {
        return Objects.toString(datos.get(campo), "").trim();
    }

    private long id(Map<String, Object> credito) {
        return ((Number) credito.get("id_cartera_credito")).longValue();
    }

    @Transactional(rollbackFor = Exception.class)
    public Resultado generar(LocalDate corte, List<Long> ids, String observacion,
            List<Integer> agencias, int usuario, String agencia) throws Exception {
        if (!LocalDate.now().equals(corte) || ids == null || ids.isEmpty()
                || ids.contains(null) || new HashSet<>(ids).size() != ids.size()
                || observacion == null || observacion.isBlank() || observacion.length() > 2000) {
            throw new IllegalArgumentException("Revise la selección, fecha y observación.");
        }
        // La consulta sin búsqueda aplica estrictamente las reglas vigentes de mora.
        var inicial = service.consultar(corte, "", agencias).detalle();
        for (Long id : ids.stream().sorted().toList()) {
            if (inicial.stream().noneMatch(c -> id(c) == id)) {
                throw new IllegalArgumentException("Hay créditos fuera del rango o agencia autorizada.");
            }
            repository.bloquear(id);
        }
        var vigentes = service.consultar(corte, "", agencias).detalle();
        List<Destino> destinos = new ArrayList<>();
        for (Long id : ids) {
            var credito = vigentes.stream().filter(c -> id(c) == id).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("La selección cambió. Consulte nuevamente."));
            if (corte.toString().equals(texto(credito, "ultimo_segundo_aviso"))) {
                throw new IllegalArgumentException("Ya existe segundo aviso hoy: " + texto(credito, "pagare"));
            }
            service.validarCalculo(credito);
            destinos.add(new Destino(credito, credito, true));

        }
        destinos.sort(Comparator.comparing((Destino d) -> texto(d.persona(), "nombre_ciudad"))
                .thenComparing(d -> texto(d.persona(), "nombre_zona"))
                .thenComparing(d -> texto(d.persona(), "nombre_sub_zona"))
                .thenComparing(d -> texto(d.persona(), "asociado"))
                .thenComparing(d -> texto(d.credito(), "pagare")));
        byte[] cartas = cartas(destinos, corte);
        byte[] control = control(destinos, corte, agencia);
        for (Destino d : destinos) {
            repository.registrar(d.credito(), d.persona(), "P",
                    observacion.trim(), usuario, corte);
        }
        String fecha = corte.toString().replace("-", "");
        return new Resultado(ids.size(), destinos.size(),
                new SegundoAvisoService.ArchivoCarta("Segundo-aviso-bloque-" + fecha + ".pdf", "", "", cartas),
                new SegundoAvisoService.ArchivoCarta("Segundo-aviso-control-entrega-" + fecha + ".pdf", "", "", control));
    }

    private byte[] cartas(List<Destino> destinos, LocalDate corte) throws Exception {
        List<SegundoAvisoPdf.Carta> cartas = new ArrayList<>();
        var agencias = new java.util.HashMap<Integer, Map<String, Object>>();
        for (Destino d : destinos) {
            int idAgencia = ((Number) d.credito().get("id_agencia")).intValue();
            var agencia = agencias.computeIfAbsent(idAgencia, repository::agenciaCarta);
            cartas.add(new SegundoAvisoPdf.Carta(d.credito(), agencia));
        }
        return pdf.generarBloque(cartas, corte);
    }

    private byte[] control(List<Destino> destinos, LocalDate corte, String agencia) throws Exception {
        var salida = new ByteArrayOutputStream();
        var documento = new Document(PageSize.LETTER.rotate(), 30, 30, 30, 30);
        PdfWriter.getInstance(documento, salida);
        documento.open();
        try {
            String grupo = null;
            PdfPTable tabla = null;
            int numero = 0;
            int subtotal = 0;
            for (Destino d : destinos) {
                String actual = texto(d.persona(), "nombre_ciudad") + " / "
                        + texto(d.persona(), "nombre_zona") + " / " + texto(d.persona(), "nombre_sub_zona");
                if (!actual.equals(grupo)) {
                    if (tabla != null) {
                        documento.add(tabla);
                        documento.add(new Paragraph("Total del grupo: " + subtotal));
                        documento.add(new Paragraph("Funcionario responsable: __________________________"));
                        documento.newPage();
                    }
                    grupo = actual;
                    subtotal = 0;
                    var titulo = new Paragraph("COOPVALLE - CONTROL DE ENTREGA - SEGUNDO AVISO",
                            new Font(Font.HELVETICA, 14, Font.BOLD));
                    titulo.setAlignment(Element.ALIGN_CENTER);
                    documento.add(titulo);
                    documento.add(new Paragraph("Fecha: " + corte + " | Agencia: " + agencia));
                    documento.add(new Paragraph("Municipio / Zona / Subzona: " + grupo));
                    tabla = new PdfPTable(new float[]{0.5f, 1.2f, 1.1f, 2.1f, 2.1f, 1.1f, 1.1f, 2.2f});
                    tabla.setWidthPercentage(100);
                    tabla.setSpacingBefore(10);
                    tabla.setHeaderRows(1);
                    tabla.setSplitRows(false);
                    for (String h : List.of("N.º", "Línea / Pagaré", "Documento", "Titular",
                            "Dirección", "Teléfono", "Fecha recibido", "Firma recibido")) {
                        tabla.addCell(new Phrase(h, new Font(Font.HELVETICA, 9, Font.BOLD)));
                    }
                }
                numero++;
                subtotal++;
                String telefono = texto(d.persona(), "celular_uno");
                if (telefono.isEmpty()) telefono = texto(d.persona(), "celular_dos");
                if (telefono.isEmpty()) telefono = texto(d.persona(), "telefono");
                for (String valor : List.of(String.valueOf(numero),
                        texto(d.credito(), "codigo_linea_credito") + " / " + texto(d.credito(), "pagare"),
                        texto(d.persona(), "documento"), texto(d.persona(), "asociado"),
                        texto(d.persona(), "direccion"), telefono, "", "")) {
                    var celda = new PdfPCell(new Phrase(valor, new Font(Font.HELVETICA, 9)));
                    celda.setMinimumHeight(42);
                    celda.setPadding(4);
                    tabla.addCell(celda);
                }
            }
            documento.add(tabla);
            documento.add(new Paragraph("Total del grupo: " + subtotal + " | Total general: " + numero));
            documento.add(new Paragraph("Funcionario responsable: __________________________"));
        } finally {
            documento.close();
        }
        return salida.toByteArray();
    }
}
