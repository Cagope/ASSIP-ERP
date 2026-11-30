package co.assip.erp.cdat.cruce_contabilidad;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.time.LocalDate;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class CdatCruceContabilidadRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String,Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("""
            SELECT id_agencia, codigo_agencia, nombre_agencia
            FROM general.datos_agencias
            WHERE id_agencia IN (:ids)
            ORDER BY codigo_agencia
            """, Map.of("ids", ids));
    }

    public List<Map<String,Object>> consultar(List<Integer> ids, LocalDate corte) {
        return jdbc.queryForList("""
            WITH parametros AS (SELECT CAST(:corte AS date) AS fecha_corte),
            agencias AS (
                SELECT id_agencia, codigo_agencia, nombre_agencia
                FROM general.datos_agencias WHERE id_agencia IN (:ids)
            ), cuentas(codigo_cuenta,nombre_cuenta) AS (
                VALUES ('21100501','CDAT A CORTO PLAZO'),
                       ('21101001','CDAT A LARGO PLAZO')
            ), cierres_cdat AS (
                SELECT DISTINCT ON (h.id_agencia) h.id_agencia,
                    h.id_cierre_mensual_cdat, h.fecha_corte AS fecha_base
                FROM cdat.cierres_mensuales_cdats h
                JOIN agencias a USING (id_agencia) CROSS JOIN parametros p
                WHERE h.estado = 'GENERADO' AND h.fecha_corte <= p.fecha_corte
                ORDER BY h.id_agencia,h.fecha_corte DESC,h.id_cierre_mensual_cdat DESC
            ), capital_base AS (
                SELECT h.id_agencia,
                    CASE WHEN d.plazo_meses >= 6 THEN '21101001' ELSE '21100501' END AS codigo_cuenta,
                    SUM(d.saldo_actual_cdat) AS capital
                FROM cierres_cdat h JOIN cdat.cierres_mensuales_cdats_detalle d
                    ON d.id_cierre_mensual_cdat=h.id_cierre_mensual_cdat AND d.id_agencia=h.id_agencia
                WHERE d.estado_cdat='A' GROUP BY 1,2
            ), aperturas AS (
                SELECT c.id_agencia,
                    CASE WHEN c.plazo_meses >= 6 THEN '21101001' ELSE '21100501' END AS codigo_cuenta,
                    COUNT(*) AS cantidad, SUM(e.valor_credito-e.valor_debito) AS valor
                FROM cdat.extractos_cuentas_cdats e JOIN cdat.cuentas_cdats c USING(id_cuenta_cdat)
                JOIN cierres_cdat h ON h.id_agencia=c.id_agencia CROSS JOIN parametros p
                WHERE e.tipo_movimiento='001' AND e.fecha_movimiento>h.fecha_base
                    AND e.fecha_movimiento<=p.fecha_corte GROUP BY 1,2
            ), fechas_cancelacion AS (
                SELECT c.*, COALESCE((SELECT MAX(e.fecha_movimiento)
                    FROM cdat.extractos_cuentas_cdats e
                    WHERE e.id_cuenta_cdat=c.id_cuenta_cdat AND e.tipo_movimiento IN ('051','052')
                        AND e.valor_debito=c.valor_apertura_cdat AND COALESCE(e.valor_credito,0)=0
                        AND e.fecha_movimiento>=c.fecha_apertura_cdat),
                    c.fecha_ultimo_traslado_interes) AS fecha_real
                FROM cdat.cuentas_cdats c JOIN agencias a USING(id_agencia)
                WHERE c.estado_cdat='C' AND c.saldo_actual_cdat=0 AND c.valor_apertura_cdat>0
            ), cancelaciones AS (
                SELECT c.id_agencia,
                    CASE WHEN c.plazo_meses>=6 THEN '21101001' ELSE '21100501' END AS codigo_cuenta,
                    COUNT(*) AS cantidad,SUM(c.valor_apertura_cdat) AS valor
                FROM fechas_cancelacion c JOIN cierres_cdat h USING(id_agencia) CROSS JOIN parametros p
                WHERE c.fecha_real>h.fecha_base AND c.fecha_real<=p.fecha_corte
                    AND c.fecha_real>=c.fecha_apertura_cdat GROUP BY 1,2
            ), periodos AS (
                SELECT pc.id_agencia,pc.ano,pc.mes,
                    (make_date(pc.ano,pc.mes,1)+interval '1 month - 1 day')::date AS fecha_base
                FROM contabilidad.periodos_contables pc JOIN agencias a USING(id_agencia)
                WHERE pc.estado='CERRADO' AND pc.mes BETWEEN 1 AND 12
            ), cierres_contables AS (
                SELECT DISTINCT ON (q.id_agencia) q.* FROM periodos q CROSS JOIN parametros p
                WHERE q.fecha_base<=p.fecha_corte ORDER BY q.id_agencia,q.fecha_base DESC
            ), saldo_base AS (
                SELECT h.id_agencia,c.codigo_cuenta,SUM(s.valor_credito-s.valor_debito) AS saldo
                FROM cierres_contables h JOIN contabilidad.periodos_contables_saldos s
                    ON s.id_agencia=h.id_agencia AND s.ano=h.ano AND s.mes=h.mes
                JOIN contabilidad.catalogo_cuentas c ON c.id_catalogo_cuenta=s.id_catalogo_cuenta
                    AND c.id_agencia=s.id_agencia JOIN cuentas k ON k.codigo_cuenta=c.codigo_cuenta
                GROUP BY 1,2
            ), movimientos AS (
                SELECT h.id_agencia,c.codigo_cuenta,COUNT(*) AS cantidad,
                    SUM(m.valor_debito) AS debitos,SUM(m.valor_credito) AS creditos
                FROM cierres_contables h JOIN contabilidad.auxiliares_contables m ON m.id_agencia=h.id_agencia
                JOIN contabilidad.catalogo_cuentas c ON c.id_catalogo_cuenta=m.id_catalogo_cuenta
                    AND c.id_agencia=m.id_agencia JOIN cuentas k ON k.codigo_cuenta=c.codigo_cuenta
                CROSS JOIN parametros p WHERE m.estado_movimiento IN ('A','C')
                    AND m.fecha_auxiliar>h.fecha_base AND m.fecha_auxiliar<=p.fecha_corte GROUP BY 1,2
            ), resultado AS (
                SELECT a.*,k.*,p.fecha_corte,h.fecha_base AS fecha_base_cdat,
                    t.fecha_base AS fecha_base_contabilidad,
                    CASE WHEN h.id_agencia IS NOT NULL THEN COALESCE(b.capital,0) END AS capital_base_cdat,
                    COALESCE(o.cantidad,0) AS cantidad_aperturas,COALESCE(o.valor,0) AS valor_aperturas,
                    COALESCE(x.cantidad,0) AS cantidad_cancelaciones,COALESCE(x.valor,0) AS valor_cancelaciones,
                    CASE WHEN h.id_agencia IS NOT NULL THEN COALESCE(b.capital,0)+COALESCE(o.valor,0)-COALESCE(x.valor,0) END AS saldo_cdat,
                    s.saldo AS saldo_base_contabilidad,COALESCE(m.cantidad,0) AS cantidad_movimientos_contables,
                    COALESCE(m.debitos,0) AS total_debitos_contables,COALESCE(m.creditos,0) AS total_creditos_contables,
                    s.saldo+COALESCE(m.creditos,0)-COALESCE(m.debitos,0) AS saldo_contabilidad
                FROM agencias a CROSS JOIN cuentas k CROSS JOIN parametros p
                LEFT JOIN cierres_cdat h ON h.id_agencia=a.id_agencia
                LEFT JOIN cierres_contables t ON t.id_agencia=a.id_agencia
                LEFT JOIN capital_base b ON b.id_agencia=a.id_agencia AND b.codigo_cuenta=k.codigo_cuenta
                LEFT JOIN aperturas o ON o.id_agencia=a.id_agencia AND o.codigo_cuenta=k.codigo_cuenta
                LEFT JOIN cancelaciones x ON x.id_agencia=a.id_agencia AND x.codigo_cuenta=k.codigo_cuenta
                LEFT JOIN saldo_base s ON s.id_agencia=a.id_agencia AND s.codigo_cuenta=k.codigo_cuenta
                LEFT JOIN movimientos m ON m.id_agencia=a.id_agencia AND m.codigo_cuenta=k.codigo_cuenta
            ) SELECT *,saldo_contabilidad-saldo_cdat AS diferencia,
                CASE WHEN saldo_cdat IS NULL THEN 'SIN CIERRE CDAT'
                     WHEN saldo_contabilidad IS NULL THEN 'SIN SALDO BASE CONTABLE'
                     WHEN saldo_contabilidad=saldo_cdat THEN 'CUADRADO' ELSE 'CON DIFERENCIA' END AS resultado_cruce
            FROM resultado ORDER BY codigo_agencia,codigo_cuenta
            """, Map.of("ids", ids, "corte", corte));
    }
}
