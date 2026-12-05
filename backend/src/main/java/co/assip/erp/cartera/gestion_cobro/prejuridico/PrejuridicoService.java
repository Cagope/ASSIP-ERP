package co.assip.erp.cartera.gestion_cobro.prejuridico;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PrejuridicoService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final PrejuridicoRepository repository;
    private final PrejuridicoCalculador calculador;

    public record Seleccion(long credito, long persona, String pagare) {}

    public record Destinatario(Map<String, Object> credito,
            Map<String, Object> persona, String tipo) {}

    public record Emision(String actuacion, LocalDate corte, LocalDate plazo,
            Map<String, Object> abogado, List<Destinatario> destinatarios) {}

    @FunctionalInterface
    public interface Generador<T> {
        T generar(Emision emision) throws Exception;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> abogados() {
        return repository.abogados();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> consultar(LocalDate corte, String buscar,
            List<Integer> agencias, String actuacion) {
        validarFecha(corte);
        validarActuacion(actuacion);
        String filtro = Objects.toString(buscar, "").trim();
        var contactos = repository.codeudores(corte, filtro, agencias, actuacion);
        Map<Long, List<Map<String, Object>>> porCredito = new LinkedHashMap<>();
        for (var contacto : contactos) {
            porCredito.computeIfAbsent(id(contacto, "id_cartera_credito"),
                    k -> new ArrayList<>()).add(contacto);
        }
        List<Map<String, Object>> resultado = new ArrayList<>();
        for (var fila : repository.detalle(corte, filtro, agencias, actuacion)) {
            Map<String, Object> credito = new LinkedHashMap<>(fila);
            credito.put("codeudores", porCredito.getOrDefault(
                    id(credito, "id_cartera_credito"), List.of()));
            calculador.completar(credito, corte);
            if (credito.get("capital_vencido") instanceof BigDecimal capital
                    && capital.signum() <= 0 && credito.get("alerta_calculo") == null) {
                credito.put("alerta_calculo", "No existe capital vencido positivo.");
            }
            resultado.add(credito);
        }
        return resultado;
    }

    // El generador debe producir los documentos en memoria antes de registrar gestiones.
    // Cualquier fallo revierte el conjunto completo de registros.
    @Transactional(rollbackFor = Exception.class)
    public <T> T emitir(String actuacion, LocalDate corte, LocalDate plazo,
            int abogadoId, List<Seleccion> seleccion, List<Integer> agencias,
            int usuario, Generador<T> generador) throws Exception {
        validarFecha(corte);
        validarActuacion(actuacion);
        if ("05".equals(actuacion) && (plazo == null || !plazo.isAfter(corte))) {
            throw new IllegalArgumentException("La fecha límite debe ser posterior al proceso.");
        }
        if (seleccion == null || seleccion.isEmpty() || usuario <= 0) {
            throw new IllegalArgumentException("Seleccione obligaciones y destinatarios.");
        }
        var abogado = repository.abogados().stream()
                .filter(a -> id(a, "id_abogado") == abogadoId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Abogado no disponible."));
        if ("05".equals(actuacion) && Objects.toString(abogado.get("firma"), "").isBlank()) {
            throw new IllegalArgumentException("El abogado no tiene firma registrada.");
        }
        Map<Long, List<Seleccion>> grupos = new TreeMap<>();
        for (Seleccion s : seleccion) {
            if (s == null || s.pagare() == null || s.pagare().isBlank()) {
                throw new IllegalArgumentException("Selección inválida.");
            }
            grupos.computeIfAbsent(s.credito(), k -> new ArrayList<>()).add(s);
        }
        List<Destinatario> destinatarios = new ArrayList<>();
        for (var grupo : grupos.entrySet()) {
            long creditoId = grupo.getKey();
            String pagare = grupo.getValue().get(0).pagare();
            buscarCredito(corte, pagare, agencias, actuacion, creditoId);
            repository.bloquear(creditoId);
            var credito = buscarCredito(corte, pagare, agencias, actuacion, creditoId);
            validarCalculo(credito);
            credito.put("garantias", repository.garantias(creditoId, agencias));
            credito.put("agencia_carta", repository.agenciaCarta((int) id(credito, "id_agencia")));
            Map<Long, Map<String, Object>> personas = new LinkedHashMap<>();
            personas.put(id(credito, "id_datos_personal"), credito);
            if ("05".equals(actuacion)) {
                for (var persona : codeudores(credito)) {
                    personas.putIfAbsent(id(persona, "id_datos_personal"), persona);
                }
            }
            for (Seleccion s : grupo.getValue()) {
                var persona = personas.remove(s.persona());
                if (persona == null || !pagare.equals(s.pagare())) {
                    throw new IllegalArgumentException("Destinatario duplicado o no autorizado.");
                }
                if (Boolean.TRUE.equals(persona.get("gestionado_hoy"))) {
                    throw new IllegalArgumentException("Gestión ya registrada: pagaré " + pagare);
                }
                destinatarios.add(new Destinatario(credito, persona, persona == credito ? "P" : "C"));
            }
        }
        T documentos = Objects.requireNonNull(generador.generar(new Emision(
                actuacion, corte, plazo, abogado, List.copyOf(destinatarios))));
        String nombre = Objects.toString(abogado.get("nombre"), "");
        String observacion = "08".equals(actuacion)
                ? "SE REMITE OBLIGACIÓN AL ABOGADO " + nombre
                    + " PARA INICIAR GESTIÓN DE COBRO PREJURÍDICO. FECHA DE REMISIÓN " + corte.format(FECHA)
                : "SE GENERA PARA ENVIO CARTA DE COBRO PREJURÍDICO. ABOGADO: " + nombre
                    + ". FECHA DE GENERACIÓN " + corte.format(FECHA)
                    + ". FECHA LÍMITE PARA PRESENTARSE " + plazo.format(FECHA);
        for (Destinatario d : destinatarios) {
            repository.registrar(d.credito(), d.persona(), d.tipo(), observacion,
                    usuario, corte, actuacion, abogadoId);
        }
        return documentos;
    }

    private Map<String, Object> buscarCredito(LocalDate corte, String pagare,
            List<Integer> agencias, String actuacion, long credito) {
        return consultar(corte, pagare, agencias, actuacion).stream()
                .filter(c -> id(c, "id_cartera_credito") == credito).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Crédito no disponible: " + pagare));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> codeudores(Map<String, Object> credito) {
        return (List<Map<String, Object>>) credito.get("codeudores");
    }

    private void validarCalculo(Map<String, Object> credito) {
        if (credito.get("alerta_calculo") != null || credito.get("total_vencido") == null
                || credito.get("total_obligacion") == null) {
            throw new IllegalArgumentException("Pagaré " + credito.get("pagare") + ": "
                    + Objects.toString(credito.get("alerta_calculo"), "Importes no disponibles."));
        }
    }

    private void validarFecha(LocalDate corte) {
        if (!LocalDate.now().equals(corte)) {
            throw new IllegalArgumentException("Seleccione la fecha actual.");
        }
    }

    private void validarActuacion(String actuacion) {
        if (!"05".equals(actuacion) && !"08".equals(actuacion)) {
            throw new IllegalArgumentException("Actuación inválida.");
        }
    }

    private long id(Map<String, Object> fila, String campo) {
        return ((Number) fila.get(campo)).longValue();
    }
}
