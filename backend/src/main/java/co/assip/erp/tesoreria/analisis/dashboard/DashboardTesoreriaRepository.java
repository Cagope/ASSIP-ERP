package co.assip.erp.tesoreria.analisis.dashboard;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class DashboardTesoreriaRepository {
    private final NamedParameterJdbcTemplate jdbc;

    // Clasificación contable centralizada; no identifica cuentas individuales.
    private static final String CAJA = "1105%";
    private static final String BANCOS = "1110%";

    private Map<String, Object> parametros(List<Integer> agencias, LocalDate corte,
                                           LocalDate inicio) {
        return Map.of("agencias", agencias, "corte", corte, "inicio", inicio,
                "caja", CAJA, "bancos", BANCOS);
    }

    public List<Map<String, Object>> agencias(List<Integer> agencias) {
        return jdbc.queryForList("""
                SELECT id_agencia, codigo_agencia, nombre_agencia
                FROM general.datos_agencias
                WHERE id_agencia IN (:agencias)
                ORDER BY codigo_agencia
                """, Map.of("agencias", agencias));
    }

    // Un cierre base por agencia y fecha; no sustituir bases faltantes por cero.
    private static final String SALDOS = """
            WITH fechas AS (/*FECHAS*/),
            bases AS (
                SELECT f.corte, a.id_agencia, p.ano, p.mes, p.fecha_cierre
                FROM fechas f
                CROSS JOIN general.datos_agencias a
                LEFT JOIN LATERAL (
                    SELECT p.ano, p.mes,
                           (make_date(p.ano,p.mes,1) + interval '1 month - 1 day')::date AS fecha_cierre
                    FROM contabilidad.periodos_contables p
                    WHERE p.id_agencia = a.id_agencia AND p.estado = 'CERRADO'
                      AND (make_date(p.ano,p.mes,1) + interval '1 month - 1 day')::date <= f.corte
                      AND EXISTS (SELECT 1 FROM contabilidad.periodos_contables_saldos s
                          WHERE s.id_agencia=p.id_agencia AND s.ano=p.ano AND s.mes=p.mes)
                    ORDER BY p.ano DESC,p.mes DESC LIMIT 1
                ) p ON true
                WHERE a.id_agencia IN (:agencias)
            ), saldos AS (
                SELECT b.corte, b.id_agencia, b.fecha_cierre, cc.id_catalogo_cuenta,
                       cc.codigo_cuenta, cc.nombre_cuenta,
                       CASE
                           WHEN cc.codigo_cuenta LIKE :caja THEN 'CAJA'
                           WHEN cc.codigo_cuenta LIKE :bancos THEN 'BANCOS'
                           WHEN cc.codigo_cuenta LIKE '1115%' THEN 'EQUIVALENTES'
                           WHEN cc.codigo_cuenta LIKE '1120%' THEN 'RESTRINGIDO'
                           ELSE 'OTROS'
                       END AS grupo,
                       CASE WHEN b.fecha_cierre IS NOT NULL THEN
                           coalesce(s.valor_debito-s.valor_credito,0) + coalesce(m.neto,0)
                       END AS saldo
                FROM bases b
                JOIN contabilidad.catalogo_cuentas cc ON cc.id_agencia=b.id_agencia
                LEFT JOIN contabilidad.periodos_contables_saldos s
                    ON s.id_agencia=b.id_agencia AND s.id_catalogo_cuenta=cc.id_catalogo_cuenta
                    AND s.ano=b.ano AND s.mes=b.mes
                LEFT JOIN LATERAL (
                    SELECT sum(coalesce(ac.valor_debito,0)-coalesce(ac.valor_credito,0)) AS neto
                    FROM contabilidad.auxiliares_contables ac
                    WHERE ac.id_agencia=b.id_agencia AND ac.id_catalogo_cuenta=cc.id_catalogo_cuenta
                      AND ac.fecha_auxiliar>b.fecha_cierre AND ac.fecha_auxiliar < b.corte + 1
                      AND trim(ac.estado_movimiento) IN ('A','C')
                ) m ON true
                WHERE cc.cuenta_operable=true
                  AND cc.codigo_cuenta LIKE '11%'
            )
            """;

    public List<Map<String, Object>> cuentas(List<Integer> agencias, LocalDate corte) {
        return jdbc.queryForList(SALDOS.replace("/*FECHAS*/", "SELECT CAST(:corte AS date) AS corte") + """
                SELECT s.*, a.codigo_agencia, a.nombre_agencia,
                       CASE WHEN s.grupo = 'BANCOS' THEN LEFT(s.codigo_cuenta, 8) END AS codigo_banco_contable,
                       CASE WHEN s.grupo = 'BANCOS' THEN COALESCE(banco.nombre_cuenta, LEFT(s.codigo_cuenta, 8)) END AS nombre_banco,
                       CASE WHEN s.saldo IS NULL THEN 'SIN_BASE'
                            WHEN s.fecha_cierre=s.corte THEN 'CERRADO' ELSE 'PROVISIONAL' END AS estado
                FROM saldos s
                JOIN general.datos_agencias a ON a.id_agencia=s.id_agencia
                LEFT JOIN contabilidad.catalogo_cuentas banco
                    ON banco.id_agencia = s.id_agencia
                    AND banco.codigo_cuenta = LEFT(s.codigo_cuenta, 8)
                    AND s.grupo = 'BANCOS'
                ORDER BY a.codigo_agencia,s.codigo_cuenta
                """, parametros(agencias,corte,corte));
    }

    public List<Map<String, Object>> evolucion(List<Integer> agencias, LocalDate inicio, LocalDate corte) {
        return jdbc.queryForList(SALDOS.replace("/*FECHAS*/", """
                SELECT least((mes + interval '1 month - 1 day')::date, CAST(:corte AS date)) AS corte
                FROM generate_series(date_trunc('month', CAST(:inicio AS date)),
                    date_trunc('month', CAST(:corte AS date)), interval '1 month') mes
                """) + """
                SELECT corte, id_agencia, grupo, sum(saldo) AS saldo_conocido,
                       count(*) FILTER (WHERE saldo IS NULL) AS cuentas_sin_base,
                       CASE WHEN bool_or(saldo IS NULL) THEN 'SIN_BASE'
                            WHEN bool_and(fecha_cierre=corte) THEN 'CERRADO' ELSE 'PROVISIONAL' END AS estado
                FROM saldos GROUP BY corte,id_agencia,grupo ORDER BY corte,id_agencia,grupo
                """, parametros(agencias,corte,inicio));
    }

    // Solo cierres mensuales disponibles; no proyectar meses históricos faltantes.
    public List<Map<String, Object>> historico(List<Integer> agencias, LocalDate inicio, LocalDate fin) {
        return jdbc.queryForList("""
                SELECT s.id_agencia, s.ano, s.mes,
                       CASE
                           WHEN cc.codigo_cuenta LIKE :caja THEN 'CAJA'
                           WHEN cc.codigo_cuenta LIKE :bancos THEN 'BANCOS'
                           WHEN cc.codigo_cuenta LIKE '1115%' THEN 'EQUIVALENTES'
                           WHEN cc.codigo_cuenta LIKE '1120%' THEN 'RESTRINGIDO'
                           ELSE 'OTROS'
                       END AS grupo,
                       CASE WHEN cc.codigo_cuenta LIKE :caja THEN 'CAJA'
                            WHEN cc.codigo_cuenta LIKE :bancos THEN LEFT(cc.codigo_cuenta, 8)
                            ELSE LEFT(cc.codigo_cuenta, 4) END AS codigo,
                       SUM(s.valor_debito - s.valor_credito) AS saldo
                FROM contabilidad.periodos_contables_saldos s
                JOIN contabilidad.catalogo_cuentas cc
                    ON cc.id_catalogo_cuenta = s.id_catalogo_cuenta
                    AND cc.id_agencia = s.id_agencia
                WHERE s.id_agencia IN (:agencias)
                    AND make_date(s.ano, s.mes, 1) BETWEEN :inicio AND :corte
                    AND cc.cuenta_operable = true
                    AND cc.codigo_cuenta LIKE '11%'
                    AND EXISTS (
                        SELECT 1 FROM contabilidad.periodos_contables p
                        WHERE p.id_agencia = s.id_agencia AND p.ano = s.ano
                            AND p.mes = s.mes AND p.estado = 'CERRADO'
                    )
                GROUP BY s.id_agencia, s.ano, s.mes, grupo, codigo
                ORDER BY s.ano, s.mes, s.id_agencia, codigo
                """, parametros(agencias, fin, inicio));
    }
}
