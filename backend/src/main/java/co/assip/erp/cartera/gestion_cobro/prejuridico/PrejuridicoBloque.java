package co.assip.erp.cartera.gestion_cobro.prejuridico;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PrejuridicoBloque {

    private final PrejuridicoService service;
    private final PrejuridicoPdf pdf;
    private final PrejuridicoExcel excel;

    public record Archivo(String nombre, String tipoContenido, byte[] contenido) {}

    public record Resultado(int creditos, int cantidad, List<Archivo> archivos,
            @com.fasterxml.jackson.annotation.JsonIgnore String abogado,
            @com.fasterxml.jackson.annotation.JsonIgnore int titulares,
            @com.fasterxml.jackson.annotation.JsonIgnore int codeudores,
            @com.fasterxml.jackson.annotation.JsonIgnore String documento,
            @com.fasterxml.jackson.annotation.JsonIgnore String tipoDestinatario) {}

    // El servicio valida agencias, destinatarios y duplicados, y registra
    // las gestiones únicamente después de generar todos los documentos.
    public Resultado generar(String actuacion, LocalDate corte, LocalDate plazo,
            int abogadoId, List<PrejuridicoService.Seleccion> seleccion,
            List<Integer> agencias, int usuario, boolean masivo, String codigoAgencia) throws Exception {
        return service.emitir(actuacion, corte, plazo, abogadoId, seleccion,
                agencias, usuario, emision -> documentos(emision, masivo, codigoAgencia));
    }

    private Resultado documentos(PrejuridicoService.Emision emision, boolean masivo,
            String codigoAgencia) throws Exception {
        var destinos = new ArrayList<>(emision.destinatarios());
        destinos.sort(Comparator
                .comparing((PrejuridicoService.Destinatario d) ->
                        Objects.toString(d.persona().get("nombre_ciudad"), ""))
                .thenComparing(d -> Objects.toString(d.persona().get("nombre_zona"), ""))
                .thenComparing(d -> Objects.toString(d.persona().get("nombre_sub_zona"), ""))
                .thenComparing(d -> Objects.toString(d.credito().get("pagare"), ""))
                .thenComparing(d -> "P".equals(d.tipo()) ? 0 : 1));

        var ordenada = new PrejuridicoService.Emision(emision.actuacion(),
                emision.corte(), emision.plazo(), emision.abogado(), List.copyOf(destinos));
        String fecha = emision.corte().format(DateTimeFormatter.BASIC_ISO_DATE);
        List<Archivo> archivos = new ArrayList<>();

        if ("08".equals(emision.actuacion())) {
            archivos.add(new Archivo("Remision-abogado-" + fecha + ".pdf",
                    "application/pdf", pdf.generar(ordenada)));
            archivos.add(new Archivo("Remision-abogado-" + fecha + ".xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    excel.generar(ordenada)));
        } else if ("05".equals(emision.actuacion())) {
            String sufijo;
            if (masivo || destinos.size() != 1) {
                sufijo = "Bloque-Agencia-" + codigoAgencia + "-" + fecha;
            } else {
                var destino = destinos.get(0);
                String titular = Objects.toString(destino.credito().get("documento"), "");
                String receptor = Objects.toString(destino.persona().get("documento"), "");
                sufijo = titular + ("P".equals(destino.tipo()) ? "" : "-" + receptor)
                        + "-" + fecha;
            }
            archivos.add(new Archivo("Cobro-prejuridico-" + sufijo + ".pdf",
                    "application/pdf", pdf.generar(ordenada)));
            archivos.add(new Archivo("Cobro-prejuridico-Control-entrega-Agencia-" + codigoAgencia + "-" + fecha + ".pdf",
                    "application/pdf", pdf.generarControlEntrega(ordenada)));
        } else {
            throw new IllegalArgumentException("Actuación inválida.");
        }

        int creditos = Math.toIntExact(destinos.stream()
                .map(d -> ((Number) d.credito().get("id_cartera_credito")).longValue())
                .distinct().count());
        int titulares = Math.toIntExact(destinos.stream()
                .filter(d -> "P".equals(d.tipo())).count());
        var unico = destinos.size() == 1 ? destinos.get(0) : null;
        return new Resultado(creditos, destinos.size(), List.copyOf(archivos),
                Objects.toString(emision.abogado().get("nombre"), ""),
                titulares, destinos.size() - titulares,
                unico == null ? "" : Objects.toString(unico.persona().get("documento"), ""),
                unico == null ? "" : ("P".equals(unico.tipo()) ? "TITULAR" : "CODEUDOR"));
    }
}
