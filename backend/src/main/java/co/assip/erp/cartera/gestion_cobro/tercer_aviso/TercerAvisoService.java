package co.assip.erp.cartera.gestion_cobro.tercer_aviso;


import co.assip.erp.cartera.gestion_cobro.tercer_aviso.dto.TercerAvisoResponseDTO;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TercerAvisoService {
    private final TercerAvisoRepository repository;
    private final TercerAvisoCalculador calculador;
    private final TercerAvisoPdf pdf;

    @Transactional(readOnly = true)
    public TercerAvisoResponseDTO consultar(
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
        return new TercerAvisoResponseDTO(corte, detalle);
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

    void validarPlazo(LocalDate corte, LocalDate plazo) {
        if (plazo == null || !plazo.isAfter(corte)) {
            throw new IllegalArgumentException("La fecha límite debe ser posterior a la fecha del proceso.");
        }
    }

    String observacionConPlazo(String observacion, LocalDate plazo) {
        String texto = observacion.trim() + ". FECHA LÍMITE PARA PRESENTARSE "
                + plazo.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        if (texto.length() > 2000) throw new IllegalArgumentException("Observación demasiado extensa.");
        return texto;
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
    public CartaGenerada generar(long id, long idPersona, String pagare, String observacion, LocalDate plazo,
            List<Integer> agencias, int usuario) throws Exception {
        LocalDate hoy = LocalDate.now();
        validarPlazo(hoy, plazo);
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
        var persona = destinatarios(credito).stream()
                .filter(p -> ((Number) p.get("id_datos_personal")).longValue() == idPersona)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Destinatario no autorizado."));
        if (Boolean.TRUE.equals(persona.get("gestionado_hoy"))) {
            throw new IllegalArgumentException("Ya se generó una carta hoy para este destinatario.");
        }
        String tipo = persona == credito ? "P" : "C";
        var agencia = repository.agenciaCarta(((Number) credito.get("id_agencia")).intValue());
        String base = "Tercer-aviso-" + tipo + "-" + segmento(persona, "documento")
                + "-" + segmento(credito, "codigo_linea_credito") + "-" + segmento(credito, "pagare");
        validarCalculo(credito);
        var archivo = new ArchivoCarta(base + ".pdf", segmento(persona, "documento"), tipo,
                pdf.generar(credito, List.of(persona), agencia, hoy, plazo));
        repository.registrar(credito, persona, tipo,
                observacionConPlazo(observacion, plazo), usuario, hoy);
        return new CartaGenerada(segmento(credito, "pagare"), 1, archivo);
    }

    // Mantener el titular y cada codeudor una sola vez.
    List<Map<String, Object>> destinatarios(Map<String, Object> credito) {
        List<Map<String, Object>> personas = new java.util.ArrayList<>();
        personas.add(credito);
        if (credito.get("codeudores") instanceof List<?> contactos) {
            for (Object contacto : contactos) {
                if (contacto instanceof Map<?, ?> mapa) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> persona = (Map<String, Object>) mapa;
                    if (personas.stream().noneMatch(p -> java.util.Objects.equals(
                            p.get("id_datos_personal"), persona.get("id_datos_personal")))) {
                        personas.add(persona);
                    }
                }
            }
        }
        return personas;
    }
}
