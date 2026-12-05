package co.assip.erp.cartera.gestion_cobro.primer_aviso;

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
public class PrimerAvisoBloque {
    private final PrimerAvisoRepository repository;
    private final PrimerAvisoService service;
    private final PrimerAvisoPdf pdf;

    public record Resultado(int creditos, int cantidad,
            PrimerAvisoService.ArchivoCarta cartas, PrimerAvisoService.ArchivoCarta control) {}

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
            if (corte.toString().equals(texto(credito, "ultimo_primer_aviso"))) {
                throw new IllegalArgumentException("Ya existe primer aviso hoy: " + texto(credito, "pagare"));
            }
            destinos.add(new Destino(credito, credito, true));
            var personas = new HashSet<Object>();
            personas.add(credito.get("id_datos_personal"));
            for (var persona : repository.codeudores(corte, texto(credito, "pagare"), agencias)) {
                if (id(persona) == id && personas.add(persona.get("id_datos_personal"))) {
                    destinos.add(new Destino(credito, persona, false));
                }
            }
        }
        destinos.sort(Comparator.comparing((Destino d) -> texto(d.persona(), "nombre_ciudad"))
                .thenComparing(d -> texto(d.persona(), "nombre_zona"))
                .thenComparing(d -> texto(d.persona(), "nombre_sub_zona"))
                .thenComparing(d -> texto(d.persona(), "asociado"))
                .thenComparing(d -> texto(d.credito(), "pagare")));
        byte[] cartas = cartas(destinos, corte);
        byte[] control = control(destinos, corte, agencia);
        for (Destino d : destinos) {
            repository.registrar(d.credito(), d.persona(), d.titular() ? "P" : "C",
                    observacion.trim(), usuario, corte);
        }
        String fecha = corte.toString().replace("-", "");
        return new Resultado(ids.size(), destinos.size(),
                new PrimerAvisoService.ArchivoCarta("Primer-aviso-bloque-" + fecha + ".pdf", "", "", cartas),
                new PrimerAvisoService.ArchivoCarta("Primer-aviso-control-entrega-" + fecha + ".pdf", "", "", control));
    }

    private byte[] cartas(List<Destino> destinos, LocalDate corte) throws Exception {
        var salida = new ByteArrayOutputStream();
        var documento = new Document();
        var copia = new PdfCopy(documento, salida);
        documento.open();
        try {
            for (Destino d : destinos) {
                var agencia = repository.agenciaCarta(((Number) d.credito().get("id_agencia")).intValue());
                var lector = new PdfReader(pdf.generar(d.credito(), List.of(d.persona()), agencia, corte, d.titular()));
                try {
                    if (lector.getNumberOfPages() != 1) {
                        throw new IllegalStateException("Una carta excede una página.");
                    }
                    copia.addPage(copia.getImportedPage(lector, 1));
                    copia.freeReader(lector);
                } finally {
                    lector.close();
                }
            }
        } finally {
            documento.close();
        }
        return salida.toByteArray();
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
                    var titulo = new Paragraph("COOPVALLE - CONTROL DE ENTREGA - PRIMER AVISO",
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
                    for (String h : List.of("N.º", "Línea / Pagaré", "Documento", "Destinatario / Calidad",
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
                        texto(d.persona(), "documento"), texto(d.persona(), "asociado") + "\n"
                                + (d.titular() ? "PRINCIPAL" : "CODEUDOR"),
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
