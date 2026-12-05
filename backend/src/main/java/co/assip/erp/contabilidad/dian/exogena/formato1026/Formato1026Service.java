package co.assip.erp.contabilidad.dian.exogena.formato1026;

import co.assip.erp.contabilidad.dian.exogena.formato1026.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
@RequiredArgsConstructor
public class Formato1026Service {
    private final Formato1026Repository repository;

    public List<Map<String, Object>> agencias() {
        var ids = SecurityUtils.getAgencias();
        if (ids.isEmpty()) {
            return List.of();
        }
        List<Map<String, Object>> agencias = new ArrayList<>(repository.agencias(ids));
        if (agencias.size() > 1) {
            agencias.add(0, Map.of(
                "id_agencia", 0,
                "codigo_agencia", "00",
                "nombre_agencia", "TODAS LAS AGENCIAS AUTORIZADAS"
            ));
        }
        return agencias;
    }

    private String agencia(Integer id) {
        return agencias().stream()
            .filter(a -> Objects.equals(((Number) a.get("id_agencia")).intValue(), id))
            .map(a -> texto(a, "codigo_agencia"))
            .findFirst().orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Agencia no autorizada"));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Formato1026ResponseDTO consultar(Formato1026RequestDTO r) {
        if (r == null || r.idAgencia() == null || r.fechaInicial() == null
                || r.fechaFinal() == null || r.fechaInicial().isAfter(r.fechaFinal())
                || r.topeMinimo() == null || r.topeMinimo().signum() < 0) {
            throw error("Indique agencia, rango de fechas válido y tope no negativo");
        }
        String codigo = agencia(r.idAgencia());
        // El consolidado solo incluye agencias autorizadas por la sesión.
        List<Integer> ids = r.idAgencia() == 0
            ? agencias().stream()
                .map(a -> ((Number) a.get("id_agencia")).intValue())
                .filter(id -> id != 0)
                .toList()
            : List.of(r.idAgencia());
        Map<Clave, BigDecimal> valores = new LinkedHashMap<>();
        Map<Clave, Map<String, Object>> personas = new LinkedHashMap<>();

        // Acumular por identificación DIAN y clasificación, antes del tope.
        for (var d : repository.creditos(ids, r.fechaInicial(), r.fechaFinal())) {
            String documento = texto(d, "documento");
            String tipo = texto(d, "tipo_documento_dian");
            String clasificacion = texto(d, "codigo_clasificacion_dian");
            if (documento.isBlank() || tipo.isBlank() || clasificacion.isBlank()
                    || d.get("tipo_dv") == null || d.get("valor_otorgado") == null) {
                throw error("Información DIAN incompleta para el documento " + documento);
            }
            String digito = Boolean.TRUE.equals(d.get("tipo_dv")) ? dv(documento) : "";
            Clave clave = new Clave(clasificacion, tipo, documento, digito);
            valores.merge(clave, new BigDecimal(d.get("valor_otorgado").toString()), BigDecimal::add);
            personas.putIfAbsent(clave, d);
        }

        List<Formato1026FilaDTO> detalle = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (var entrada : valores.entrySet()) {
            if (entrada.getValue().compareTo(r.topeMinimo()) < 0) {
                continue;
            }
            detalle.add(fila(entrada.getKey(), personas.get(entrada.getKey()), entrada.getValue()));
            total = total.add(entrada.getValue());
        }
        return new Formato1026ResponseDTO(r, codigo, valores.size(),
            valores.size() - detalle.size(), total, detalle);
    }

    private static Formato1026FilaDTO fila(Clave clave, Map<String, Object> d, BigDecimal valor) {
        boolean natural = texto(d, "tipo_persona").equals("1");
        String nombres = mayus(texto(d, "nombres"));
        String[] partes = nombres.split(" ", 2);
        return new Formato1026FilaDTO(clave.codigo(), clave.tipo(), clave.documento(), clave.dv(),
            natural ? mayus(texto(d, "primer_apellido")) : "",
            natural ? mayus(texto(d, "segundo_apellido")) : "",
            natural ? partes[0] : "",
            natural && partes.length > 1 ? partes[1].trim() : "",
            natural ? "" : nombres.substring(0, Math.min(nombres.length(), 50)),
            respaldo(texto(d, "direccion"), "NO POSEE"),
            respaldo(texto(d, "codigo_departamento"), "EE"),
            respaldo(texto(d, "codigo_ciudad"), "EEE"), valor);
    }

    // Módulo 11 del Formato 1020; la necesidad de DV proviene del catálogo.
    private static String dv(String documento) {
        int[] pesos = {3, 7, 13, 17, 19, 23, 29, 37, 41, 43, 47, 53, 59, 67, 71};
        if (!documento.matches("[0-9]{1,15}")) {
            throw error("NIT inválido para calcular DV: " + documento);
        }
        int suma = 0;
        for (int i = 0; i < documento.length(); i++) {
            suma += (documento.charAt(documento.length() - 1 - i) - '0') * pesos[i];
        }
        int resto = suma % 11;
        return Integer.toString(resto < 2 ? resto : 11 - resto);
    }

    private static String texto(Map<String, Object> d, String campo) {
        return Objects.toString(d.get(campo), "").trim();
    }

    private static String mayus(String s) {
        return s.toUpperCase(Locale.ROOT);
    }

    private static String respaldo(String s, String otro) {
        return s.isBlank() ? otro : s;
    }

    private static ResponseStatusException error(String mensaje) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }

    private record Clave(String codigo, String tipo, String documento, String dv) {}
}
