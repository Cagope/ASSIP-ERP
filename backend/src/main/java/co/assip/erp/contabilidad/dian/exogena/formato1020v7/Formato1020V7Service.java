package co.assip.erp.contabilidad.dian.exogena.formato1020v7;

import co.assip.erp.contabilidad.dian.exogena.formato1020v7.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
@RequiredArgsConstructor
public class Formato1020V7Service {
    private final Formato1020V7Repository repository;
    private static final BigDecimal CERO = BigDecimal.ZERO;

    public List<Map<String, Object>> agencias() {
        var ids = SecurityUtils.getAgencias();
        if (ids.isEmpty()) return List.of();
        return repository.agencias(ids);
    }

    private String agencia(Integer id) {
        return agencias().stream()
            .filter(a -> Objects.equals(((Number) a.get("id_agencia")).intValue(), id))
            .map(a -> texto(a, "codigo_agencia"))
            .findFirst().orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Agencia no autorizada"));
    }

    public List<Map<String, Object>> periodos(Integer id) {
        agencia(id);
        return repository.periodos(id);
    }

    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Formato1020V7ResponseDTO consultar(Formato1020V7RequestDTO r) {
        String codigo = agencia(r.idAgencia());
        if (r.anio() == null || r.anio() < 1900 || r.anio() > 9999
                || r.mes() == null || r.mes() < 1 || r.mes() > 12
                || r.version() == null
                || !Set.of("ORIGINAL_VB6", "AJUSTADA_ERP").contains(r.version())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parámetros inválidos");
        }
        boolean original = r.version().equals("ORIGINAL_VB6");
        YearMonth periodo = YearMonth.of(r.anio(), r.mes());
        LocalDate inicio = periodo.atDay(1);
        LocalDate fin = periodo.atEndOfMonth();
        if (repository.periodos(r.idAgencia()).stream().noneMatch(x ->
                ((Number) x.get("anio")).intValue() == r.anio()
                && ((Number) x.get("mes")).intValue() == r.mes())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No existe cierre mensual generado");
        }

        // Selección del cierre y recuperación de cancelados del mes anterior.
        var cierre = repository.cierre(r.idAgencia(), fin);
        Set<Long> activosAnteriores = new HashSet<>();
        for (var a : repository.cierre(r.idAgencia(), inicio.minusDays(1))) {
            if (texto(a, "estado_cdat").equals("A")) activosAnteriores.add(id(a));
        }
        Map<Long, Map<String, Object>> intereses = new HashMap<>();
        for (var i : repository.intereses(r.idAgencia(), inicio, fin)) intereses.put(id(i), i);
        Map<String, Map<String, Object>> todos = new HashMap<>();
        Map<String, Fila> filas = new LinkedHashMap<>();
        for (var d : cierre) {
            String numero = numero(d);
            todos.put(numero, d);
            boolean activo = texto(d, "estado_cdat").equals("A");
            boolean cancelado = texto(d, "estado_cdat").equals("C");
            boolean enMes = dentro(fecha(d, "fecha_ultima_liquidacion"), inicio, fin);
            boolean recuperado = cancelado && !enMes && activosAnteriores.contains(id(d));
            if (!activo && !(cancelado && enMes) && !recuperado) continue;
            Fila f = new Fila(d);
            LocalDate apertura = fecha(d, "fecha_apertura_cdat");
            f.tipo = cancelado && enMes ? "3" : !recuperado && dentro(apertura, inicio, fin) ? "1" : "4";
            f.inicial = recuperado ? monto(d, "saldo_actual_cdat") : dentro(apertura, inicio, fin) ? CERO
                : apertura != null && apertura.isAfter(fin) ? monto(d, "valor_apertura_cdat") : monto(d, "saldo_actual_cdat");
            f.inversion = !recuperado && dentro(apertura, inicio, fin) ? monto(d, "valor_apertura_cdat") : CERO;
            f.saldo = activo ? monto(d, "valor_apertura_cdat") : CERO;
            var i = intereses.getOrDefault(id(d), Map.of());
            f.causados = monto(i, "causados");
            f.pagados = monto(i, "pagados");
            f.retencion = monto(i, "retencion");
            filas.put(numero, f);
        }

        // Renovaciones: orden estable de auxiliares; la versión original conserva coincidencias múltiples.
        var auxiliares = repository.auxiliares(r.idAgencia(), original ? periodo.atDay(1).withDayOfYear(1) : inicio,
            original ? LocalDate.of(r.anio(), 12, 31) : fin);
        Map<List<String>, Map<String, Object>> primerosCreditos = new HashMap<>();
        for (var a : auxiliares) {
            if (monto(a, "valor_credito").signum() != 0) primerosCreditos.putIfAbsent(comprobante(a), a);
        }
        var cancelados = filas.values().stream().filter(f -> f.tipo.equals("3")).toList();
        int renovaciones = 0;
        for (Fila f : cancelados) {
            for (var a : auxiliares) {
                if (!texto(a, "documento").equals(texto(f.d, "documento"))
                        || monto(a, "valor_debito").compareTo(f.inicial) != 0) continue;
                if (!original && !segmento(texto(a, "detalle_movimiento"), 14, 6).equals(numero(f.d))) continue;
                var credito = primerosCreditos.get(comprobante(a));
                if (credito == null) continue;
                String nuevo = segmento(texto(credito, "detalle_movimiento"), 11, 6);
                if (!todos.containsKey(nuevo)) continue;
                Fila destino = filas.get(nuevo);
                if (destino != null) {
                    destino.tipo = "2";
                    destino.inversion = monto(destino.d, "valor_apertura_cdat").subtract(f.inicial);
                    destino.inicial = f.inicial;
                    destino.causados = destino.causados.add(f.causados);
                    destino.pagados = destino.pagados.add(f.pagados);
                    destino.retencion = destino.retencion.add(f.retencion);
                }
                f.eliminar = true;
                renovaciones++;
            }
        }

        // Depuración de títulos sin aplicar topes por titular.
        var institucion = repository.institucion();
        List<Formato1020V7FilaDTO> detalle = new ArrayList<>();
        for (Fila f : filas.values()) {
            if (f.eliminar
                    || (f.inicial.signum() == 0 && f.saldo.signum() == 0)) continue;
            detalle.add(f.exportar(codigo, institucion));
        }
        return new Formato1020V7ResponseDTO(r, codigo, filas.size(), renovaciones,
            filas.size() - detalle.size(), detalle);
    }

    private static List<String> comprobante(Map<String, Object> a) {
        return List.of(texto(a, "tipo_comprobante"), texto(a, "numero_comprobante"));
    }
    private static long id(Map<String, Object> d) { return ((Number) d.get("id_cuenta_cdat")).longValue(); }
    private static String texto(Map<String, Object> d, String k) { return Objects.toString(d.get(k), "").trim(); }
    private static BigDecimal monto(Map<String, Object> d, String k) { return new BigDecimal(Objects.toString(d.get(k), "0")); }
    private static LocalDate fecha(Map<String, Object> d, String k) {
        Object v = d.get(k);
        return v == null ? null : v instanceof java.sql.Date s ? s.toLocalDate() : LocalDate.parse(v.toString());
    }
    private static boolean dentro(LocalDate f, LocalDate i, LocalDate t) { return f != null && !f.isBefore(i) && !f.isAfter(t); }
    private static String segmento(String s, int i, int n) { return s.length() < i+n ? "" : s.substring(i,i+n); }
    private static String numero(Map<String, Object> d) {
        String s = texto(d, "codigo_cdat");
        return s.substring(Math.max(0, s.length()-6));
    }
    private static String mayus(String s) { return s.toUpperCase(Locale.ROOT); }
    private static String limite(String s, int n) { return s.substring(0, Math.min(s.length(), n)); }
    private static String respaldo(String s, String otro) { return s.isBlank() ? otro : s; }
    private static String tipoDian(String s) {
        return switch (s) {
            case "R" -> "11";
            case "T" -> "12";
            case "E" -> "21";
            case "N" -> "31";
            default -> "13";
        };
    }
    private static String dv(String documento) {
        int[] pesos = {3,7,13,17,19,23,29,37,41,43,47,53,59,67,71};
        if (!documento.matches("[0-9]{1,15}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "NIT inválido para calcular DV");
        int suma = 0;
        for (int i=0; i<documento.length(); i++) suma += (documento.charAt(documento.length()-1-i)-'0')*pesos[i];
        int resto = suma % 11;
        return Integer.toString(resto < 2 ? resto : 11-resto);
    }

    private static class Fila {
        final Map<String, Object> d;
        final String documento, tipoDocumento, digito;
        String tipo;
        BigDecimal inicial, inversion, saldo, causados, pagados, retencion;
        boolean eliminar;
        Fila(Map<String, Object> d) {
            this.d = d;
            documento = texto(d, "documento");
            tipoDocumento = tipoDian(texto(d, "tipo_documento"));
            digito = tipoDocumento.equals("31") ? dv(documento) : "";
        }
        Formato1020V7FilaDTO exportar(String agencia, Map<String, Object> inst) {
            boolean existe = d.get("persona_encontrada") != null;
            boolean natural = existe && texto(d, "tipo_persona").equals("1");
            String nombres = mayus(texto(d, "nombres"));
            String[] partes = nombres.split(" ", 2);
            return new Formato1020V7FilaDTO(tipoDocumento, documento, digito,
                natural ? mayus(texto(d, "primer_apellido")) : "",
                natural ? mayus(texto(d, "segundo_apellido")) : "",
                natural ? partes[0] : "", natural && partes.length > 1 ? partes[1].trim() : "",
                !existe ? "ERROR EN TERCEROS" : natural ? "" : limite(nombres,50),
                respaldo(texto(d,"direccion"), limite(mayus(texto(inst,"direccion_agencia")),50)),
                respaldo(texto(d,"codigo_departamento"), texto(inst,"codigo_departamento")),
                respaldo(texto(d,"codigo_ciudad"), texto(inst,"codigo_ciudad")),
                "169", agencia + numero(d), "3", tipo, inicial, inversion, causados, pagados, retencion, saldo);
        }
    }
}
