package co.assip.erp.contabilidad.dian.exogena.formato1019v9;

import co.assip.erp.contabilidad.dian.exogena.formato1019v9.dto.*;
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
public class Formato1019V9Service {
    private final Formato1019V9Repository repository;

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
    public Formato1019V9ResponseDTO consultar(Formato1019V9RequestDTO r) {
        if (r == null || r.idAgencia() == null || r.anio() == null || r.mes() == null
                || r.anio() < 1900 || r.anio() > 9999 || r.mes() < 1 || r.mes() > 12
                || r.topeSaldos() == null || r.topeMovimientosCredito() == null
                || r.topeSaldos().signum() < 0 || r.topeMovimientosCredito().signum() < 0) {
            throw error("Indique agencia, año, mes y topes no negativos");
        }
        String codigo = agencia(r.idAgencia());
        List<Integer> ids = r.idAgencia() == 0
            ? agencias().stream().map(a -> ((Number) a.get("id_agencia")).intValue())
                .filter(id -> id != 0).toList()
            : List.of(r.idAgencia());
        var periodo = java.time.YearMonth.of(r.anio(), r.mes());
        var cuentas = repository.cuentas(ids, periodo.atDay(1), periodo.atEndOfMonth());
        Map<Clave, BigDecimal> saldos = new HashMap<>();
        Map<Clave, BigDecimal> creditos = new HashMap<>();
        Map<Map<String, Object>, Clave> claves = new LinkedHashMap<>();
        for (var d : cuentas) {
            if (numero(d, "sin_catalogo").signum() != 0) {
                throw error("Movimiento sin parametrización DIAN en cuenta " + texto(d, "codigo"));
            }
            String documento = texto(d, "documento");
            String tipo = texto(d, "tipo_documento_dian");
            if (documento.isBlank() || tipo.isBlank() || d.get("tipo_dv") == null) {
                throw error("Identificación DIAN incompleta en cuenta " + texto(d, "codigo"));
            }
            Clave clave = new Clave(tipo, documento, Boolean.TRUE.equals(d.get("tipo_dv")) ? dv(documento) : "");
            claves.put(d, clave);
            saldos.merge(clave, numero(d, "saldo"), BigDecimal::add);
            creditos.merge(clave, numero(d, "creditos"), BigDecimal::add);
        }
        String direccion = texto(repository.institucion(), "direccion_agencia");
        List<Formato1019V9FilaDTO> detalle = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (var entrada : claves.entrySet()) {
            var d = entrada.getKey();
            var clave = entrada.getValue();
            // Primero el tope por titular; después la exclusión individual del VB6.
            if (saldos.get(clave).compareTo(r.topeSaldos()) < 0
                    && creditos.get(clave).compareTo(r.topeMovimientosCredito()) < 0) {
                continue;
            }
            if (numero(d, "anual").signum() == 0 && numero(d, "creditos").signum() == 0) {
                continue;
            }
            detalle.add(fila(clave, d, direccion));
            total = total.add(numero(d, "saldo"));
        }
        return new Formato1019V9ResponseDTO(r, codigo, cuentas.size(),
            cuentas.size() - detalle.size(), total, detalle);
    }

    private static BigDecimal numero(Map<String, Object> d, String campo) {
        return new BigDecimal(Objects.toString(d.get(campo), "0"));
    }

    private static BigDecimal promedio(BigDecimal valor, long cantidad) {
        return cantidad == 0 ? BigDecimal.ZERO : valor.divide(BigDecimal.valueOf(cantidad),
            0, java.math.RoundingMode.FLOOR);
    }

    private static Formato1019V9FilaDTO fila(Clave clave, Map<String, Object> d, String direccion) {
        boolean natural = texto(d, "tipo_persona").equals("1");
        String nombres = mayus(texto(d, "nombres"));
        String[] partes = nombres.split(" ", 2);
        long nc = numero(d, "cantidad_creditos").longValueExact();
        long nd = numero(d, "cantidad_debitos").longValueExact();
        BigDecimal cr = numero(d, "creditos");
        BigDecimal db = numero(d, "debitos");
        BigDecimal promedioDiario = numero(d, "promedio");
        if (Boolean.TRUE.equals(d.get("tiene_movimientos"))) {
            promedioDiario = promedioDiario.setScale(0, java.math.RoundingMode.HALF_EVEN);
        }
        return new Formato1019V9FilaDTO(clave.tipo(), clave.documento(), clave.dv(),
            natural ? mayus(texto(d, "primer_apellido")) : "",
            natural ? mayus(texto(d, "segundo_apellido")) : "",
            natural ? partes[0] : "",
            natural && partes.length > 1 ? partes[1].trim() : "",
            natural ? "" : nombres.substring(0, Math.min(nombres.length(), 50)),
            respaldo(texto(d, "direccion"), direccion),
            respaldo(texto(d, "codigo_departamento"), "EE"),
            respaldo(texto(d, "codigo_ciudad"), "EEE"), "169", texto(d, "codigo"),
            texto(d, "tipo_cuenta"), "10", numero(d, "saldo"), promedioDiario,
            numero(d, "mediana"), numero(d, "maximo"), numero(d, "minimo"),
            cr, nc, promedio(cr, nc), numero(d, "mediana_creditos"), db, nd, promedio(db, nd));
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

    private record Clave(String tipo, String documento, String dv) {}
}
