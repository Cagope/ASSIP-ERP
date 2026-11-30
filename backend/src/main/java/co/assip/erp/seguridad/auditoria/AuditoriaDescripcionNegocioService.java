package co.assip.erp.seguridad.auditoria;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Traduce identificadores técnicos a identificadores de negocio para auditoría.
 * No consulta cuerpos de solicitudes ni modifica los procesos operativos.
 */
@Service
@RequiredArgsConstructor
public class AuditoriaDescripcionNegocioService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditoriaDescripcionNegocioService.class);

    private static final Pattern CREDITO = Pattern.compile(
            "^/api/v1/cartera/consulta-creditos/(\\d+)(?:/(integral|extracto|seguros|alivios|intereses-causados))?/?$"
    );
    private static final Pattern CUENTA = Pattern.compile(
            "^/api/v1/depositos/cuentas-ahorro/(\\d+)/?$"
    );

    // Consultas de Evaluación de Cartera: únicamente descripciones del log.
    private static final Pattern EVALUACION = Pattern.compile(
            "^/api/v1/cartera/evaluaciones/(\\d+)(?:/(.*))?/?$"
    );

    private final JdbcTemplate jdbc;

    public String describirConsulta(String ruta, String descripcionOriginal) {
        try {
            Matcher evaluacion = EVALUACION.matcher(ruta);
            if (evaluacion.matches()) {
                return describirEvaluacion(
                        Integer.parseInt(evaluacion.group(1)),
                        evaluacion.group(2), descripcionOriginal);
            }
            Matcher credito = CREDITO.matcher(ruta);
            if (credito.matches()) {
                return describirCredito(Integer.parseInt(credito.group(1)), credito.group(2), descripcionOriginal);
            }
            Matcher cuenta = CUENTA.matcher(ruta);
            if (cuenta.matches()) {
                return describirCuenta(Integer.parseInt(cuenta.group(1)), descripcionOriginal);
            }
        } catch (Exception ex) {
            LOGGER.warn("No fue posible decodificar el registro de auditoría para la ruta {}", ruta, ex);
        }
        return descripcionOriginal;
    }

    private String describirEvaluacion(int id, String recurso, String original) {
        List<Map<String, Object>> filas = jdbc.queryForList("""
                SELECT fecha_corte
                FROM cartera.evaluaciones_cartera
                WHERE id_evaluacion_cartera = ?
                """, id);
        if (filas.isEmpty()) return original;

        String fecha = valor(filas.get(0), "fecha_corte");
        String detalle = " de la evaluación de cartera No. " + id
                + ", correspondiente al corte " + fecha + ".";
        if (recurso == null || recurso.isBlank()) {
            return "Consultó la información" + detalle;
        }
        if ("resultados".equals(recurso)) {
            return "Consultó los resultados" + detalle;
        }
        if (recurso.startsWith("resultados/detalle/accion/")) {
            String accion = recurso.substring("resultados/detalle/accion/".length());
            String tipo = switch (accion.toUpperCase()) {
                case "R" -> "recalificados";
                case "H" -> "habilitados";
                case "M" -> "mantenidos";
                default -> "de acción " + accion;
            };
            return "Consultó el detalle de créditos " + tipo + detalle;
        }
        if ("resultados/insumos/hoja-vida".equals(recurso)) {
            return "Consultó los insumos históricos de Hoja de Vida" + detalle;
        }
        if ("resultados/insumos/morosidad".equals(recurso)) {
            return "Consultó los insumos de morosidad" + detalle;
        }
        if (recurso.matches("resultados/\\d+/detalle")) {
            return "Consultó el detalle de criterios del crédito evaluado" + detalle;
        }
        if (recurso.matches("resultados/\\d+")) {
            return "Consultó el resultado individual de un crédito" + detalle;
        }
        return original;
    }

    private String describirCredito(int id, String tipo, String original) {
        List<Map<String, Object>> filas = jdbc.queryForList("""
                SELECT c.pagare_cartera AS pagare,
                       c.codigo_linea_credito AS linea_codigo,
                       c.nombre_linea_credito AS linea_nombre,
                       dp.documento AS documento
                FROM cartera.vw_cartera_creditos_total c
                LEFT JOIN hoja_vida.datos_personales dp
                       ON dp.id_datos_personal = c.id_datos_personal
                WHERE c.id_cartera_credito = ?
                """, id);
        if (filas.isEmpty()) return original;
        Map<String, Object> f = filas.get(0);
        String accion = switch (tipo == null ? "" : tipo) {
            case "integral" -> "Consultó la información integral";
            case "extracto" -> "Consultó el extracto";
            case "seguros" -> "Consultó los seguros";
            case "alivios" -> "Consultó los alivios";
            case "intereses-causados" -> "Consultó los intereses causados";
            default -> "Consultó el detalle";
        };
        return accion + " del crédito, pagaré " + valor(f, "pagare")
                + ", línea " + valor(f, "linea_codigo") + " - " + valor(f, "linea_nombre")
                + ", asociado con documento " + valor(f, "documento") + " (id crédito " + id + ").";
    }

    private String describirCuenta(int id, String original) {
        List<Map<String, Object>> filas = jdbc.queryForList("""
                SELECT ca.codigo_cuenta AS cuenta,
                       fa.codigo_forma AS forma_codigo,
                       fa.nombre_forma AS forma_nombre,
                       ag.codigo_agencia AS agencia_codigo,
                       ag.nombre_agencia AS agencia_nombre,
                       dp.documento AS documento
                FROM depositos.cuentas_ahorro ca
                LEFT JOIN depositos.formas_ahorro fa ON fa.id_forma_ahorro = ca.id_forma_ahorro
                LEFT JOIN general.datos_agencias ag ON ag.id_agencia = ca.id_agencia
                LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal = ca.id_datos_personal
                WHERE ca.id_cuenta_ahorro = ?
                """, id);
        if (filas.isEmpty()) return original;
        Map<String, Object> f = filas.get(0);
        return "Consultó el detalle de la cuenta de ahorros " + valor(f, "cuenta")
                + ", forma de ahorro " + valor(f, "forma_codigo") + " - " + valor(f, "forma_nombre")
                + ", agencia " + valor(f, "agencia_codigo") + " - " + valor(f, "agencia_nombre")
                + ", titular con documento " + valor(f, "documento") + " (id cuenta " + id + ").";
    }

    private static String valor(Map<String, Object> fila, String campo) {
        Object dato = fila.get(campo);
        return dato == null || dato.toString().isBlank() ? "NO DISPONIBLE" : dato.toString().trim();
    }
}
