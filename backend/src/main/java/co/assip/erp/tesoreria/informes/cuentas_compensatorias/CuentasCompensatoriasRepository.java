package co.assip.erp.tesoreria.informes.cuentas_compensatorias;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class CuentasCompensatoriasRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("""
                SELECT id_agencia, codigo_agencia, nombre_agencia
                FROM general.datos_agencias
                WHERE id_agencia IN (:ids)
                ORDER BY codigo_agencia
                """, Map.of("ids", ids));
    }

    public List<Map<String, Object>> bases(List<Integer> ids, LocalDate inicio) {
        return jdbc.queryForList("""
                SELECT a.id_agencia, a.codigo_agencia, a.nombre_agencia,
                       p.ano, p.mes, p.fecha_cierre
                FROM general.datos_agencias a
                LEFT JOIN LATERAL (
                    SELECT p.ano, p.mes,
                           (make_date(p.ano,p.mes,1) + interval '1 month - 1 day')::date AS fecha_cierre
                    FROM contabilidad.periodos_contables p
                    WHERE p.id_agencia = a.id_agencia AND p.estado = 'CERRADO'
                      AND (make_date(p.ano,p.mes,1) + interval '1 month - 1 day')::date < :inicio
                      AND EXISTS (
                          SELECT 1 FROM contabilidad.periodos_contables_saldos s
                          WHERE s.id_agencia = p.id_agencia AND s.ano = p.ano AND s.mes = p.mes
                      )
                    ORDER BY p.ano DESC, p.mes DESC LIMIT 1
                ) p ON true
                WHERE a.id_agencia IN (:ids)
                ORDER BY a.codigo_agencia
                """, Map.of("ids", ids, "inicio", inicio));
    }

    // Una serie por cuenta: saldo base, movimientos previos y movimientos diarios.
    public List<Map<String, Object>> diarios(int agencia, int ano, int mes,
            LocalDate base, LocalDate inicio, LocalDate fin, String grupo) {
        return jdbc.queryForList("""
                WITH cuentas AS (
                    SELECT c.id_catalogo_cuenta, c.codigo_cuenta, c.nombre_cuenta,
                           a.codigo_agencia, a.nombre_agencia,
                           COALESCE(s.valor_debito,0) - COALESCE(s.valor_credito,0) AS base
                    FROM contabilidad.catalogo_cuentas c
                    JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
                    LEFT JOIN contabilidad.periodos_contables_saldos s
                        ON s.id_agencia = c.id_agencia AND s.id_catalogo_cuenta = c.id_catalogo_cuenta
                        AND s.ano = :ano AND s.mes = :mes
                    WHERE c.id_agencia = :agencia AND c.cuenta_operable = true
                      AND c.codigo_cuenta IN ('11101001002', '11101001005', '11101001006')
                      AND (:grupo = 'TODAS' OR c.codigo_cuenta = :grupo)
                ), movimientos AS (
                    SELECT ac.id_catalogo_cuenta, ac.fecha_auxiliar::date AS fecha,
                           SUM(COALESCE(ac.valor_debito,0)) AS debitos,
                           SUM(COALESCE(ac.valor_credito,0)) AS creditos
                    FROM contabilidad.auxiliares_contables ac
                    JOIN cuentas c ON c.id_catalogo_cuenta = ac.id_catalogo_cuenta
                    WHERE ac.id_agencia = :agencia
                      AND ac.fecha_auxiliar >= CAST(:base AS date) + 1
                      AND ac.fecha_auxiliar < CAST(:fin AS date) + 1
                      AND TRIM(ac.estado_movimiento) IN ('A','C')
                    GROUP BY ac.id_catalogo_cuenta, ac.fecha_auxiliar::date
                ), previos AS (
                    SELECT id_catalogo_cuenta, SUM(debitos-creditos) AS neto
                    FROM movimientos WHERE fecha < :inicio GROUP BY id_catalogo_cuenta
                ), serie AS (
                    SELECT c.id_catalogo_cuenta, c.codigo_cuenta, c.nombre_cuenta,
                           c.codigo_agencia, c.nombre_agencia, d.fecha::date AS fecha,
                           c.base + COALESCE(p.neto,0) AS saldo_inicial,
                           COALESCE(m.debitos,0) AS debitos, COALESCE(m.creditos,0) AS creditos
                    FROM cuentas c
                    CROSS JOIN generate_series(CAST(:inicio AS date), CAST(:fin AS date), interval '1 day') d(fecha)
                    LEFT JOIN previos p ON p.id_catalogo_cuenta = c.id_catalogo_cuenta
                    LEFT JOIN movimientos m ON m.id_catalogo_cuenta = c.id_catalogo_cuenta AND m.fecha = d.fecha::date
                )
                SELECT *, saldo_inicial + SUM(debitos-creditos) OVER (
                    PARTITION BY id_catalogo_cuenta ORDER BY fecha ROWS UNBOUNDED PRECEDING
                ) AS saldo
                FROM serie ORDER BY codigo_cuenta, id_catalogo_cuenta, fecha
                """, Map.of("agencia", agencia, "ano", ano, "mes", mes,
                "base", base, "inicio", inicio, "fin", fin, "grupo", grupo));
    }
}
