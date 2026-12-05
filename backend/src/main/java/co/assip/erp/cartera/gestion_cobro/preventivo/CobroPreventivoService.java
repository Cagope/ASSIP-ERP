package co.assip.erp.cartera.gestion_cobro.preventivo;

import java.util.Locale;
import java.time.format.DateTimeFormatter;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.cartera.gestion_cobro.preventivo.dto.CobroPreventivoRegistroDTO;
import co.assip.erp.cartera.gestion_cobro.preventivo.dto.CobroPreventivoResponseDTO;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Map;
import java.util.LinkedHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CobroPreventivoService {

    private final CobroPreventivoRepository repository;
    private final CobroPreventivoCalculador calculador;
    private final LogEventoService auditoria;

    @Transactional(readOnly = true)
    public CobroPreventivoResponseDTO consultar(
            LocalDate desde, LocalDate hasta, List<Integer> agencias) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            throw new IllegalArgumentException(
                    "La fecha final debe ser igual o posterior a la inicial.");
        }
        List<Map<String, Object>> detalle = repository.detalle(desde, hasta, agencias)
                .stream()
                .map(this::proyectar)
                .toList();
        // Agrupar las relaciones sin repetir la proyección financiera.
        Map<List<String>, List<Map<String, Object>>> porCredito = new LinkedHashMap<>();
        for (var codeudor : repository.codeudores(desde, hasta, agencias)) {
            porCredito.computeIfAbsent(clave(codeudor, "documento_titular"),
                    k -> new ArrayList<>()).add(codeudor);
        }
        List<Map<String, Object>> filas = new ArrayList<>();
        for (var titular : detalle) {
            titular.remove("id_cartera_credito");
            titular.remove("id_datos_personal");
            titular.put("calidad", "TITULAR");
            filas.add(titular);
            for (var codeudor : porCredito.getOrDefault(
                    clave(titular, "documento"), List.of())) {
                Map<String, Object> fila = new LinkedHashMap<>(titular);
                for (String campo : List.of("documento", "asociado", "celular_uno",
                        "celular_dos", "telefono")) {
                    fila.put(campo, codeudor.get(campo));
                }
                fila.remove("id_cartera_credito");
                fila.remove("id_datos_personal");
                fila.put("calidad", "CODEUDOR");
                for (String campo : List.of("codigo_forma_ahorro", "nombre_forma_ahorro",
                        "codigo_ahorro", "valor_cuota_maestro", "capital_cuota",
                        "intereses_cuota", "total_cuota", "alerta_calculo")) {
                    fila.put(campo, null);
                }
                filas.add(fila);
            }
        }
        return new CobroPreventivoResponseDTO(desde, hasta, filas);
    }

    private List<String> clave(Map<String, Object> fila, String documento) {
        return List.of(
                Objects.toString(fila.get("codigo_agencia"), ""),
                Objects.toString(fila.get("codigo_linea_credito"), ""),
                Objects.toString(fila.get("pagare"), ""),
                Objects.toString(fila.get(documento), ""));
    }

    private Map<String, Object> proyectar(Map<String, Object> origen) {
        Map<String, Object> fila = new LinkedHashMap<>(origen);
        try {
            var resultado = calculador.calcular(origen);
            fila.put("capital_cuota", resultado.capital());
            fila.put("intereses_cuota", resultado.intereses());
            fila.put("total_cuota", resultado.capital().add(resultado.intereses()));
            fila.put("alerta_calculo", null);
        } catch (IllegalArgumentException | ArithmeticException ex) {
            // Una inconsistencia no debe ocultar los demás créditos.
            fila.put("capital_cuota", null);
            fila.put("intereses_cuota", null);
            fila.put("total_cuota", null);
            fila.put("alerta_calculo", ex.getMessage());
        }
        return fila;
    }

    @Transactional
    public CobroPreventivoRegistroDTO registrar(
            LocalDate desde, LocalDate hasta, List<Integer> agencias,
            Integer usuario, String agencia, HttpServletRequest request) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            throw new IllegalArgumentException("Rango de fechas inválido.");
        }
        repository.bloquearRegistro();
        if (!repository.tipoSmsActivo()) {
            throw new IllegalStateException("El tipo de gestión SMS no está activo.");
        }
        int registrados = 0;
        int duplicados = 0;
        int sinCelular = 0;
        for (var origen : repository.detalle(desde, hasta, agencias)) {
            var fila = proyectar(origen);
            String celular = celularValido(fila);
            if (celular.isEmpty()) {
                sinCelular++;
                continue;
            }
            String mensaje = ("Señor(a) " + fila.get("asociado")
                    + ", COOPVALLE le recuerda que la cuota de su crédito "
                    + fila.get("nombre_linea_credito") + ", pagaré " + fila.get("pagare")
                    + ", vence el día " + LocalDate.parse(fila.get("fecha_vencimiento").toString())
                        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + ". Recuerde realizar su pago oportunamente. Si ya realizó el pago, "
                    + "haga caso omiso a este mensaje. Gracias.")
                    .toUpperCase(Locale.ROOT);
            Map<String, Object> datos = new LinkedHashMap<>();
            datos.put("credito", fila.get("id_cartera_credito"));
            datos.put("persona", fila.get("id_datos_personal"));
            // Días vencidos de capital, no el código de clasificación de mora.
            datos.put("mora", fila.get("dias_mora"));
            datos.put("inicial", fila.get("valor_desembolsado"));
            datos.put("saldo", fila.get("saldo_actual"));
            datos.put("capital", fila.get("capital_cuota"));
            datos.put("interes", fila.get("intereses_cuota"));
            datos.put("celular", celular);
            datos.put("mensaje", mensaje);
            datos.put("usuario", usuario);
            if (repository.registrar(datos) == 1) {
                registrados++;
            } else {
                duplicados++;
            }
        }
        if (registrados > 0) {
            auditoria.registrarEvento(usuario, "CARTERA", "REGISTRAR COBRO PREVENTIVO SMS",
                    "Agencia=" + agencia + " | Desde=" + desde + " | Hasta=" + hasta
                    + " | Registrados=" + registrados + " | Duplicados=" + duplicados
                    + " | Sin celular=" + sinCelular + " | Envío externo no verificado", request);
        }
        return new CobroPreventivoRegistroDTO(
                registrados, duplicados, sinCelular);
    }

    // Mismo criterio de selección de celular que el Excel del proveedor.
    private String celularValido(Map<String, Object> fila) {
        for (String campo : List.of("celular_uno", "celular_dos", "telefono")) {
            String dato = Objects.toString(fila.get(campo), "").replaceAll("[\\s()+-]", "");
            if (dato.matches("573[0-9]{9}")) {
                dato = dato.substring(2);
            }
            if (dato.matches("3[0-9]{9}")) {
                return dato;
            }
        }
        return "";
    }
}
