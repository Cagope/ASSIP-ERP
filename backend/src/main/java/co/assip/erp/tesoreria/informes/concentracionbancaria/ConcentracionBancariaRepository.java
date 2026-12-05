package co.assip.erp.tesoreria.informes.concentracionbancaria;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class ConcentracionBancariaRepository {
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
                       LEFT(cc.codigo_cuenta, 8) AS grupo,
                       CASE LEFT(cc.codigo_cuenta, 8)
                           WHEN '11100504' THEN 'Banco de Bogotá'
                           WHEN '11100505' THEN 'Banco Popular'
                           WHEN '11100506' THEN 'Davivienda'
                           WHEN '11101001' THEN 'Coopcentral'
                           ELSE 'Banco sin clasificar - ' || LEFT(cc.codigo_cuenta, 8)
                       END AS nombre_banco,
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
                  AND cc.codigo_cuenta LIKE :bancos
            )
            """;

    public List<Map<String, Object>> cuentas(List<Integer> agencias, LocalDate corte) {
        return jdbc.queryForList(SALDOS.replace("/*FECHAS*/", "SELECT CAST(:corte AS date) AS corte") + """
                SELECT s.*, a.codigo_agencia, a.nombre_agencia,
                       CASE WHEN s.saldo IS NULL THEN 'SIN_BASE'
                            WHEN s.fecha_cierre=s.corte THEN 'CERRADO' ELSE 'PROVISIONAL' END AS estado
                FROM saldos s
                JOIN general.datos_agencias a ON a.id_agencia=s.id_agencia
                ORDER BY a.codigo_agencia,s.codigo_cuenta
                """, parametros(agencias,corte,corte));
    }


    // Doce cierres calendario anteriores; nunca sustituir un cierre faltante por cero.
    public List<Map<String, Object>> historico(List<Integer> agencias, LocalDate corte) {
        return jdbc.queryForList(SALDOS.replace("/*FECHAS*/", """
                SELECT (date_trunc('month', CAST(:corte AS date))
                        - n * interval '1 month' - interval '1 day')::date AS corte
                FROM generate_series(0, 11) AS n
                """) + """
                SELECT s.corte, s.id_agencia, a.codigo_agencia, a.nombre_agencia, s.grupo, s.nombre_banco,
                       CASE WHEN bool_and(coalesce(s.fecha_cierre = s.corte, false)) THEN sum(s.saldo) END AS saldo,
                       CASE WHEN bool_and(coalesce(s.fecha_cierre = s.corte, false)) THEN 'CERRADO'
                            ELSE 'SIN_CIERRE' END AS estado
                FROM saldos s
                JOIN general.datos_agencias a ON a.id_agencia = s.id_agencia
                GROUP BY s.corte, s.id_agencia, a.codigo_agencia, a.nombre_agencia, s.grupo, s.nombre_banco
                ORDER BY s.corte, a.codigo_agencia
                """, parametros(agencias, corte, corte));
    }

    // Cierre estrictamente anterior al corte para explicar incluso un mes cerrado.
    public List<Map<String, Object>> baseAuxiliar(Integer agencia, Integer cuenta, LocalDate corte) {
        return jdbc.queryForList("""
                SELECT c.codigo_cuenta, c.nombre_cuenta, a.codigo_agencia, a.nombre_agencia,
                       p.fecha_cierre,
                       CASE WHEN p.fecha_cierre IS NOT NULL THEN
                           COALESCE(s.valor_debito - s.valor_credito, 0)
                       END AS saldo_inicial
                FROM contabilidad.catalogo_cuentas c
                JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
                LEFT JOIN LATERAL (
                    SELECT p.ano, p.mes,
                           (make_date(p.ano, p.mes, 1) + interval '1 month - 1 day')::date AS fecha_cierre
                    FROM contabilidad.periodos_contables p
                    WHERE p.id_agencia = c.id_agencia AND p.estado = 'CERRADO'
                      AND (make_date(p.ano, p.mes, 1) + interval '1 month - 1 day')::date < :corte
                      AND EXISTS (SELECT 1 FROM contabilidad.periodos_contables_saldos s
                          WHERE s.id_agencia = p.id_agencia AND s.ano = p.ano AND s.mes = p.mes)
                    ORDER BY p.ano DESC, p.mes DESC LIMIT 1
                ) p ON true
                LEFT JOIN contabilidad.periodos_contables_saldos s
                    ON s.id_agencia = c.id_agencia AND s.id_catalogo_cuenta = c.id_catalogo_cuenta
                    AND s.ano = p.ano AND s.mes = p.mes
                WHERE c.id_agencia = :agencia AND c.id_catalogo_cuenta = :cuenta
                  AND c.cuenta_operable = true AND c.codigo_cuenta LIKE '1110%'
                """, Map.of("agencia", agencia, "cuenta", cuenta, "corte", corte));
    }

    public List<Map<String, Object>> movimientos(Integer agencia, Integer cuenta,
                                                  LocalDate base, LocalDate corte) {
        return jdbc.queryForList("""
                SELECT ac.id_auxiliar_contable, ac.fecha_auxiliar,
                       TRIM(ac.tipo_comprobante) AS tipo_comprobante,
                       TRIM(ac.numero_comprobante) AS numero_comprobante,
                       ac.detalle_movimiento,
                       COALESCE(ac.valor_debito, 0) AS valor_debito,
                       COALESCE(ac.valor_credito, 0) AS valor_credito
                FROM contabilidad.auxiliares_contables ac
                WHERE ac.id_agencia = :agencia AND ac.id_catalogo_cuenta = :cuenta
                  AND ac.fecha_auxiliar > :base AND ac.fecha_auxiliar < :corte + 1
                  AND TRIM(ac.estado_movimiento) IN ('A', 'C')
                ORDER BY ac.fecha_auxiliar, ac.id_auxiliar_contable
                """, Map.of("agencia", agencia, "cuenta", cuenta, "base", base, "corte", corte));
    }

}
