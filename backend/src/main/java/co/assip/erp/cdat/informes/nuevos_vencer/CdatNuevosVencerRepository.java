package co.assip.erp.cdat.informes.nuevos_vencer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.util.*;
import java.time.LocalDate;
@Repository
@RequiredArgsConstructor
public class CdatNuevosVencerRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<Map<String,Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias WHERE id_agencia IN (:ids) ORDER BY codigo_agencia", Map.of("ids", ids));
    }
    public List<Map<String,Object>> detalle(List<Integer> ids, String tipo, LocalDate desde, LocalDate hasta, LocalDate hoy, boolean incluirVencidos) {
        String fecha = switch(tipo) {
            case "NUEVOS" -> "fecha_apertura_cdat";
            case "CANCELADOS" -> "fecha_cancelacion_cdat";
            default -> "fecha_vencimiento_cdat";
        };
        String condicion = switch(tipo) {
            case "CANCELADOS" -> " AND estado_cdat = 'C'";
            case "POR_VENCER" -> " AND estado_cdat = 'A'";
            case "VENCIDOS" -> " AND estado_cdat = 'A' AND fecha_vencimiento_cdat < :hoy";
            default -> "";
        };
        String valor = Set.of("POR_VENCER", "VENCIDOS").contains(tipo) ? "saldo_actual_cdat" : "valor_apertura_cdat";
        // Los vencidos activos se incluyen sin límite inferior cuando se solicita.
        String rango = fecha + " BETWEEN :desde AND :hasta";
        if ("POR_VENCER".equals(tipo)) {
            String futuros = "(fecha_vencimiento_cdat >= :hoy AND " + rango + ")";
            rango = incluirVencidos
                    ? "(fecha_vencimiento_cdat < :hoy OR " + futuros + ")"
                    : futuros;
        }
        String sql = """
            SELECT id_cuenta_cdat, id_datos_personal, id_agencia, codigo_agencia, nombre_agencia,
                   codigo_cdat, documento, nombre_completo_apellidos AS titular,
                   estado_cdat, descripcion_estado_cdat, fecha_apertura_cdat,
                   fecha_vencimiento_cdat, fecha_cancelacion_cdat, plazo_meses, plazo_dias,
                   nombre_amortizacion, amortizacion_deposito, tasa_nominal_anual,
                   codigo_forma_ahorro, codigo_cuenta_ahorro, valor_apertura_cdat,
                   saldo_actual_cdat, origen_cdat, id_cuenta_cdat_origen,
                   departamento_residencia, ciudad_residencia, nombre_zona, nombre_sub_zona,
                   barrio, direccion_residencia, telefono, celular_uno, celular_dos, correo_personal,
                   %s AS fecha_referencia, %s AS valor_informe,
                   CASE WHEN estado_cdat <> 'A' OR fecha_vencimiento_cdat IS NULL THEN 'NO APLICA'
                        WHEN fecha_vencimiento_cdat < :hoy THEN 'VENCIDO'
                        WHEN fecha_vencimiento_cdat = :hoy THEN 'VENCE HOY'
                        ELSE 'POR VENCER' END AS situacion_vencimiento
            FROM cdat.vw_cdat_cuentas_total_extendida
            WHERE id_agencia IN (:ids) AND %s
            """.formatted(fecha, valor, rango) + condicion + " ORDER BY fecha_referencia, codigo_agencia, codigo_cdat, id_cuenta_cdat";
        return jdbc.queryForList(sql, Map.of("ids", ids, "desde", desde, "hasta", hasta, "hoy", hoy));
    }
}
