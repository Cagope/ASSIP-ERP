package co.assip.erp.cartera.gestion_cobro.informes.cartera_abogados;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.*;
import co.assip.erp.cartera.gestion_cobro.informes.cartera_abogados.dto.*;

@Repository
@RequiredArgsConstructor
public class CarteraAbogadosRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias() {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias ORDER BY codigo_agencia", Map.of());
    }

    public Map<String, List<Map<String, Object>>> filtros(List<Integer> agencias) {
        return Map.of("abogados", jdbc.queryForList("""
            SELECT DISTINCT ab.id_abogado,
                trim(concat_ws(' ', d.primer_apellido, d.segundo_apellido, d.nombres)) AS nombre_abogado
            FROM cartera.abogados ab
            JOIN hoja_vida.datos_personales d ON d.id_datos_personal = ab.id_datos_personal
            JOIN cartera.gestiones_cobro g ON g.id_abogado = ab.id_abogado
            JOIN cartera.tipos_gestion_cobro t ON t.id_tipo_gestion_cobro = g.id_tipo_gestion_cobro
            JOIN cartera.carteras_creditos c ON c.id_cartera_credito = g.id_cartera_credito
            WHERE c.id_agencia IN (:agencias) AND t.codigo = '08'
            ORDER BY nombre_abogado
            """, Map.of("agencias", agencias)));
    }

    public List<Map<String, Object>> consultar(CarteraAbogadosFiltroDTO f, List<Integer> agencias) {
        var p = new MapSqlParameterSource().addValue("agencias", agencias)
                .addValue("desde", f.desde()).addValue("hasta", f.hasta());
        var sql = new StringBuilder("""
            WITH remisiones AS (
                SELECT g.*, row_number() OVER (PARTITION BY g.id_cartera_credito
                    ORDER BY g.fecha_gestion DESC, g.hora_gestion DESC NULLS LAST,
                        g.id_gestion_cobro DESC) AS orden
                FROM cartera.gestiones_cobro g
                JOIN cartera.tipos_gestion_cobro t ON t.id_tipo_gestion_cobro = g.id_tipo_gestion_cobro
                JOIN cartera.carteras_creditos c ON c.id_cartera_credito = g.id_cartera_credito
                WHERE t.codigo = '08' AND c.id_agencia IN (:agencias)
                    AND g.fecha_gestion <= CURRENT_DATE
            )
            SELECT g.id_abogado AS control_abogado, a.codigo_agencia, a.nombre_agencia,
                c.pagare_cartera AS pagare, d.documento,
                trim(concat_ws(' ', d.primer_apellido, d.segundo_apellido, d.nombres)) AS nombre_persona,
                coalesce(nullif(trim(concat_ws(' ', da.primer_apellido, da.segundo_apellido, da.nombres)), ''),
                    'SIN ABOGADO') AS nombre_abogado,
                v.nombre_linea_credito, c.codigo_estado_cartera, v.descripcion_estado_cartera,
                v.descripcion_estado_juridico, g.fecha_gestion AS fecha_remision,
                g.hora_gestion AS hora_remision, CURRENT_DATE - g.fecha_gestion AS dias_desde_remision,
                g.saldo_actual AS saldo_al_remitir, v.saldo_actual,
                g.saldo_actual - v.saldo_actual AS variacion_saldo,
                g.dias_mora AS mora_al_remitir, m.mora_actual,
                m.mora_actual - g.dias_mora AS variacion_mora,
                p.cantidad_pagos, p.capital_recuperado, p.intereses, p.intereses_mora,
                p.seguros, p.aportes, p.otros_conceptos, p.total_recaudado,
                p.total_recaudado - (p.capital_recuperado + p.intereses + p.intereses_mora
                    + p.seguros + p.aportes + p.otros_conceptos) AS diferencia_conciliacion,
                p.primer_pago_posterior, p.ultimo_pago_posterior,
                CASE WHEN g.saldo_actual > 0 THEN round(p.capital_recuperado * 100 / g.saldo_actual, 2) END
                    AS porcentaje_recuperacion,
                CASE WHEN v.saldo_actual IS NULL THEN 'SIN INFORMACION'
                    WHEN v.saldo_actual <= 0 THEN 'SALDADO'
                    WHEN c.codigo_estado_cartera <> 'A' THEN 'NO ACTIVO'
                    WHEN m.mora_actual IS NULL THEN 'SIN INFORMACION'
                    WHEN m.mora_actual = 0 THEN 'NORMALIZADO'
                    WHEN g.dias_mora IS NULL THEN 'SIN INFORMACION'
                    WHEN m.mora_actual < g.dias_mora THEN 'MEJORO'
                    WHEN m.mora_actual = g.dias_mora THEN 'MANTIENE MORA'
                    ELSE 'AUMENTO MORA' END AS estado_evolucion,
                CASE WHEN g.hora_gestion IS NULL THEN 'SIN HORA: EXCLUYE PAGOS DEL MISMO DIA'
                    ELSE 'FECHA Y HORA' END AS criterio_recaudo
            FROM remisiones g
            JOIN cartera.carteras_creditos c ON c.id_cartera_credito = g.id_cartera_credito
            JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
            LEFT JOIN hoja_vida.datos_personales d ON d.id_datos_personal = c.id_datos_personal
            LEFT JOIN cartera.abogados ab ON ab.id_abogado = g.id_abogado
            LEFT JOIN hoja_vida.datos_personales da ON da.id_datos_personal = ab.id_datos_personal
            LEFT JOIN cartera.vw_cartera_creditos_total v ON v.id_cartera_credito = c.id_cartera_credito
            CROSS JOIN LATERAL (SELECT CASE WHEN v.proxima_fecha_capital IS NULL AND v.proxima_fecha_interes IS NULL
                THEN NULL ELSE greatest(CURRENT_DATE - least(v.proxima_fecha_capital, v.proxima_fecha_interes), 0)
                END AS mora_actual) m
            CROSS JOIN LATERAL (
                SELECT count(*) AS cantidad_pagos,
                    coalesce(sum(e.valor_capital), 0) AS capital_recuperado,
                    coalesce(sum(coalesce(e.valor_interes_causado, 0) + coalesce(e.valor_interes_ingreso, 0)
                        + coalesce(e.valor_interes_anticipado, 0)), 0) AS intereses,
                    coalesce(sum(e.valor_interes_mora), 0) AS intereses_mora,
                    coalesce(sum(e.valor_seguro), 0) AS seguros,
                    coalesce(sum(e.valor_aportes), 0) AS aportes,
                    coalesce(sum(coalesce(e.valor_papeleria, 0) + coalesce(e.valor_fondo_garantia, 0)
                        + coalesce(e.otros_valores, 0)), 0) AS otros_conceptos,
                    coalesce(sum(x.valor_pago), 0) AS total_recaudado,
                    min(e.fecha_pago) AS primer_pago_posterior, max(e.fecha_pago) AS ultimo_pago_posterior
                FROM cartera.extractos_cartera e
                CROSS JOIN LATERAL (SELECT coalesce(e.pago_efectivo, 0) + coalesce(e.pago_cheques, 0)
                    + coalesce(e.pago_notas, 0) + coalesce(e.pago_consignacion, 0)
                    + coalesce(e.pago_pse, 0) + coalesce(e.otro_pago, 0) AS valor_pago) x
                WHERE e.id_cartera_credito = g.id_cartera_credito AND e.estado = 'A'
                    AND e.tipo_comprobante IN ('XX', 'CC') AND x.valor_pago > 0
                    AND e.fecha_pago <= CURRENT_DATE AND e.hora <= LOCALTIMESTAMP
                    AND (CASE WHEN g.hora_gestion IS NULL THEN e.fecha_pago > g.fecha_gestion
                        ELSE e.hora > g.fecha_gestion + g.hora_gestion END)
            ) p
            WHERE g.orden = 1 AND g.fecha_gestion BETWEEN :desde AND :hasta
            """);
        if (f.idAbogado() != null) {
            sql.append(" AND g.id_abogado = :abogado");
            p.addValue("abogado", f.idAbogado());
        }
        if (f.estadoCredito() != null && !f.estadoCredito().isBlank()) {
            sql.append(" AND c.codigo_estado_cartera = :estado");
            p.addValue("estado", f.estadoCredito());
        }
        sql.append(" ORDER BY a.codigo_agencia, c.pagare_cartera");
        return jdbc.queryForList(sql.toString(), p);
    }
}
