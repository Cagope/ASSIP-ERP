package co.assip.erp.cartera.gestion_cobro.segundo_aviso;


import co.assip.erp.cartera.gestion_cobro.segundo_aviso.dto.SegundoAvisoResponseDTO;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SegundoAvisoService {
    private final SegundoAvisoRepository repository;
    private final SegundoAvisoCalculador calculador;
    private final SegundoAvisoPdf pdf;

    @Transactional(readOnly = true)
    public SegundoAvisoResponseDTO consultar(
            LocalDate corte, String buscar, List<Integer> agencias) {
        // Los saldos son actuales: no simular cortes históricos.
        if (!LocalDate.now().equals(corte)) {
            throw new IllegalArgumentException("Seleccione la fecha actual.");
        }
        String filtro = buscar == null ? "" : buscar.trim();
        var contactos = repository.codeudores(corte, filtro, agencias);
        List<Map<String, Object>> detalle = repository.detalle(corte, filtro, agencias).stream().map(fila -> {
            Map<String, Object> datos = new LinkedHashMap<>(fila);
            datos.put("codeudores", contactos.stream()
                    .filter(x -> fila.get("id_cartera_credito").equals(x.get("id_cartera_credito")))
                    .toList());
            calculador.completar(datos, corte);
            return datos;
        }).filter(datos -> datos.get("capital_vencido") == null
                || ((java.math.BigDecimal) datos.get("capital_vencido")).signum() > 0)
                .toList();
        return new SegundoAvisoResponseDTO(corte, detalle);
    }

    // Revalidar los importes consultados antes de emitir cualquier carta.
    void validarCalculo(Map<String, Object> credito) {
        if (credito.get("capital_vencido") == null
                || credito.get("interes_corriente_estimado") == null
                || credito.get("subtotal_estimado") == null
                || credito.get("alerta_calculo") != null) {
            String motivo = java.util.Objects.toString(credito.get("alerta_calculo"),
                    "Importes no disponibles.");
            throw new IllegalArgumentException("Pagaré " + credito.get("pagare")
                    + ": no se pudo calcular capital e intereses. " + motivo);
        }
    }

    public record ArchivoCarta(String nombre, String destinatario, String calidad, byte[] contenido) {}

    public record CartaGenerada(String pagare, int cantidad, ArchivoCarta consolidado) {}

    private String segmento(Map<String, Object> datos, String campo) {
        String valor = java.util.Objects.toString(datos.get(campo), "").trim();
        if (valor.isEmpty() || !valor.matches("[a-zA-Z0-9_-]+")) {
            throw new IllegalArgumentException("Dato inválido para nombre de archivo: " + campo);
        }
        return valor;
    }

    @Transactional(rollbackFor = Exception.class)
    public CartaGenerada generar(long id, String pagare, String observacion,
            List<Integer> agencias, int usuario) throws Exception {
        LocalDate hoy = LocalDate.now();
        if (pagare == null || pagare.isBlank() || observacion == null
                || observacion.isBlank() || observacion.length() > 2000) {
            throw new IllegalArgumentException("Complete la observación y el pagaré.");
        }
        // Verificar autorización antes de bloquear la obligación.
        var previo = consultar(hoy, pagare, agencias).detalle().stream()
                .filter(x -> ((Number) x.get("id_cartera_credito")).longValue() == id)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Crédito no disponible."));
        repository.bloquear(id);
        var credito = consultar(hoy, pagare, agencias).detalle().stream()
                .filter(x -> ((Number) x.get("id_cartera_credito")).longValue() == id)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Crédito no disponible."));
        if (hoy.toString().equals(String.valueOf(credito.get("ultimo_segundo_aviso")))) {
            throw new IllegalArgumentException("Ya existe un segundo aviso generado hoy para este crédito.");
        }
        List<Map<String, Object>> personas = new java.util.ArrayList<>();
        personas.add(credito);
        for (var persona : repository.codeudores(hoy, pagare, agencias)) {
            if (credito.get("id_cartera_credito").equals(persona.get("id_cartera_credito"))
                    && personas.stream().noneMatch(x -> x.get("id_datos_personal")
                        .equals(persona.get("id_datos_personal")))) {
                personas.add(persona);
            }
        }
        var agencia = repository.agenciaCarta(((Number) credito.get("id_agencia")).intValue());
        String titular = segmento(credito, "documento");
        String sufijo = segmento(credito, "codigo_linea_credito") + "-"
                + segmento(credito, "pagare");
        String base = "Segundo-aviso-" + titular + "-" + sufijo;
        validarCalculo(credito);
        var consolidado = new ArchivoCarta(base + ".pdf", "", "",
                pdf.generar(credito, personas, agencia, hoy));
        repository.registrar(credito, credito, "P", observacion.trim(), usuario, hoy);
        return new CartaGenerada(segmento(credito, "pagare"), 1, consolidado);
    }
}
