package co.assip.erp.contabilidad.dian.exogena.formato1010v9;

import co.assip.erp.contabilidad.dian.exogena.formato1010v9.dto.*;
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
public class Formato1010V9Service {
    private final Formato1010V9Repository repository;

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

    public List<Map<String, Object>> periodos() {
        return repository.periodos();
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Formato1010V9ResponseDTO consultar(Formato1010V9RequestDTO r) {
        if (r == null || r.idAgencia() == null || r.anio() == null || r.mes() == null
                || r.anio() < 1900 || r.anio() > 9999 || r.mes() < 1 || r.mes() > 12) {
            throw error("Indique agencia, año y mes válidos");
        }
        var autorizadas = agencias();
        var agencia = autorizadas.stream()
            .filter(a -> Objects.equals(((Number) a.get("id_agencia")).intValue(), r.idAgencia()))
            .findFirst().orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Agencia no autorizada"));
        List<Integer> ids = r.idAgencia() == 0
            ? autorizadas.stream().map(a -> ((Number) a.get("id_agencia")).intValue())
                .filter(id -> id != 0).toList()
            : List.of(r.idAgencia());
        boolean cerrado = periodos().stream().anyMatch(p ->
            ((Number) p.get("anio")).intValue() == r.anio()
                && ((Number) p.get("mes")).intValue() == r.mes());
        if (!cerrado) {
            throw error("El período no tiene cierre definitivo de Depósitos");
        }
        var aportes = repository.aportes(ids, r.anio(), r.mes());
        BigDecimal total = aportes.stream().map(a -> numero(a, "saldo"))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (!aportes.isEmpty() && total.signum() == 0) {
            throw error("El total de aportes es cero; no se puede calcular la participación");
        }
        String direccion = texto(repository.institucion(), "direccion_agencia");
        List<Formato1010V9FilaDTO> detalle = new ArrayList<>();
        for (var a : aportes) {
            String documento = texto(a, "documento");
            String tipo = texto(a, "tipo_documento_dian");
            if (documento.isBlank() || tipo.isBlank() || a.get("tipo_dv") == null) {
                throw error("Existe un asociado sin identificación DIAN completa");
            }
            boolean natural = texto(a, "tipo_persona").equals("1");
            String nombres = mayus(texto(a, "nombres"));
            String[] partes = nombres.split(" ", 2);
            BigDecimal saldo = numero(a, "saldo");
            // Conservar la participación exacta y separar seis posiciones para el informe.
            BigDecimal porcentaje = saldo.multiply(BigDecimal.valueOf(100))
                .divide(total, 18, java.math.RoundingMode.HALF_UP);
            BigDecimal porcentajeReporte = saldo.multiply(BigDecimal.valueOf(100))
                .divide(total, 6, java.math.RoundingMode.HALF_UP);
            int parteEntera = porcentajeReporte.intValue();
            String decimales = String.format(Locale.ROOT, "%06d",
                porcentajeReporte.remainder(BigDecimal.ONE).abs()
                    .movePointRight(6).intValueExact());
            detalle.add(new Formato1010V9FilaDTO(tipo, documento,
                Boolean.TRUE.equals(a.get("tipo_dv")) ? dv(documento) : "",
                natural ? mayus(texto(a, "primer_apellido")) : "",
                natural ? mayus(texto(a, "segundo_apellido")) : "",
                natural ? partes[0] : "",
                natural && partes.length > 1 ? partes[1].trim() : "",
                natural ? "" : nombres,
                respaldo(texto(a, "direccion"), direccion),
                respaldo(texto(a, "codigo_departamento"), "EE"),
                respaldo(texto(a, "codigo_ciudad"), "EEE"), "169",
                saldo, BigDecimal.ZERO, porcentaje, parteEntera, decimales));
        }
        return new Formato1010V9ResponseDTO(r, texto(agencia, "codigo_agencia"),
            texto(agencia, "nombre_agencia"), detalle.size(), total, detalle);
    }

    private static BigDecimal numero(Map<String, Object> d, String campo) {
        return new BigDecimal(Objects.toString(d.get(campo), "0"));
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

}
