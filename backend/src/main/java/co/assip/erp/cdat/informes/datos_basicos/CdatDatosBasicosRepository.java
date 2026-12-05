package co.assip.erp.cdat.informes.datos_basicos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.util.*;
@Repository
@RequiredArgsConstructor
public class CdatDatosBasicosRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<Map<String,Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias WHERE id_agencia IN (:ids) ORDER BY codigo_agencia", Map.of("ids",ids));
    }
    public List<Map<String,Object>> detalle(List<Integer> ids, String estado) {
        return jdbc.queryForList("""
            SELECT id_datos_personal, codigo_agencia, codigo_cdat, documento,
                   nombre_completo_apellidos AS titular,
                   estado_cdat, descripcion_estado_cdat,
                   fecha_apertura_cdat, fecha_vencimiento_cdat,
                   plazo_meses, plazo_dias, nombre_amortizacion,
                   tasa_nominal_anual, codigo_forma_ahorro,
                   codigo_cuenta_ahorro, valor_apertura_cdat, saldo_actual_cdat
            FROM cdat.vw_cdat_cuentas_total_extendida
            WHERE id_agencia IN (:ids)
              AND (:estado = 'TODOS' OR estado_cdat = :estado)
            ORDER BY codigo_agencia, codigo_cdat, id_cuenta_cdat
            """, Map.of("ids", ids, "estado", estado));
    }

    public List<Map<String,Object>> periodos(List<Integer> ids) {
        return jdbc.queryForList("""
            SELECT anio, mes FROM cdat.cierres_mensuales_cdats
            WHERE id_agencia IN (:ids) AND estado = 'GENERADO'
            GROUP BY anio, mes HAVING COUNT(DISTINCT id_agencia) = :cantidad
            ORDER BY anio DESC, mes DESC
            """, Map.of("ids", ids, "cantidad", ids.size()));
    }

    public List<Map<String,Object>> historico(List<Integer> ids, String estado, int anio, int mes) {
        return jdbc.queryForList("""
            SELECT d.id_datos_personal, a.codigo_agencia, d.codigo_cdat, d.documento,
                   d.nombre_completo AS titular, d.estado_cdat,
                   CASE d.estado_cdat WHEN 'A' THEN 'ACTIVO' WHEN 'C' THEN 'CANCELADO' ELSE d.estado_cdat END AS descripcion_estado_cdat,
                   d.fecha_apertura_cdat, d.fecha_vencimiento_cdat, d.plazo_meses, d.plazo_dias,
                   COALESCE(am.nombre_amortizacion, d.amortizacion_deposito) AS nombre_amortizacion,
                   d.tasa_nominal_anual,
                   NULL::text AS codigo_forma_ahorro, d.codigo_cuenta_ahorro,
                   d.valor_apertura_cdat, d.saldo_actual_cdat
            FROM cdat.cierres_mensuales_cdats c
            JOIN cdat.cierres_mensuales_cdats_detalle d ON d.id_cierre_mensual_cdat = c.id_cierre_mensual_cdat
            JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
            LEFT JOIN cdat.amortizaciones_cdats am
                   ON am.codigo_amortizacion = d.amortizacion_deposito
            WHERE c.id_agencia IN (:ids) AND c.estado = 'GENERADO'
              AND c.anio = :anio AND c.mes = :mes
              AND (:estado = 'TODOS' OR d.estado_cdat = :estado)
            ORDER BY a.codigo_agencia, d.codigo_cdat
            """, Map.of("ids", ids, "estado", estado, "anio", anio, "mes", mes));
    }

    public List<Map<String,Object>> historia(List<Integer> ids, String estado, int hasta) {
        return jdbc.queryForList("""
            WITH periodos AS (
                SELECT anio, mes FROM cdat.cierres_mensuales_cdats
                WHERE id_agencia IN (:ids) AND estado = 'GENERADO'
                GROUP BY anio, mes HAVING COUNT(DISTINCT id_agencia) = :cantidad
            )
            SELECT p.anio, p.mes, COUNT(d.id_cuenta_cdat) AS cantidad,
                   COUNT(DISTINCT d.id_datos_personal) AS titulares,
                   COALESCE(SUM(d.saldo_actual_cdat) FILTER (WHERE d.estado_cdat = 'A'),0) AS saldo,
                   SUM(d.saldo_actual_cdat * d.tasa_nominal_anual) FILTER (WHERE d.estado_cdat = 'A' AND d.tasa_nominal_anual IS NOT NULL)
                   / NULLIF(SUM(d.saldo_actual_cdat) FILTER (WHERE d.estado_cdat = 'A' AND d.tasa_nominal_anual IS NOT NULL),0) AS tasa
            FROM periodos p JOIN cdat.cierres_mensuales_cdats c ON c.anio=p.anio AND c.mes=p.mes
            LEFT JOIN cdat.cierres_mensuales_cdats_detalle d ON d.id_cierre_mensual_cdat=c.id_cierre_mensual_cdat
                AND (:estado = 'TODOS' OR d.estado_cdat = :estado)
            WHERE c.id_agencia IN (:ids) AND c.estado='GENERADO' AND p.anio*100+p.mes <= :hasta
            GROUP BY p.anio,p.mes ORDER BY p.anio,p.mes
            """, Map.of("ids",ids,"cantidad",ids.size(),"estado",estado,"hasta",hasta));
    }
}
