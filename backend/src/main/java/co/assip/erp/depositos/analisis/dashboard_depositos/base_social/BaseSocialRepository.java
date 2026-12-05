package co.assip.erp.depositos.analisis.dashboard_depositos.base_social;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class BaseSocialRepository {
    private final NamedParameterJdbcTemplate jdbc;

    // Se reconstruye el saldo por persona y día, sin usar saldos actuales.
    private static final String HISTORIAL = """
        WITH movimientos AS (
            SELECT c.id_datos_personal, e.fecha_movimiento::date AS fecha,
                   SUM(COALESCE(e.valor_credito, 0) - COALESCE(e.valor_debito, 0)) AS neto
            FROM depositos.cuentas_ahorro c
            JOIN depositos.formas_ahorro f USING (id_forma_ahorro)
            JOIN depositos.extractos_cuentas_ahorros e USING (id_cuenta_ahorro)
            WHERE TRIM(f.codigo_forma) = '01'
              AND c.id_agencia IN (:agencias)
              AND c.fecha_apertura_cuenta <= :fin
              AND e.fecha_movimiento < CAST(:fin AS date) + 1
              AND c.id_datos_personal IS NOT NULL
            GROUP BY c.id_datos_personal, e.fecha_movimiento::date
        ), saldos AS (
            SELECT *, SUM(neto) OVER (PARTITION BY id_datos_personal ORDER BY fecha) AS saldo
            FROM movimientos
        ), historial AS (
            SELECT *, LAG(saldo, 1, 0::numeric) OVER (
                       PARTITION BY id_datos_personal ORDER BY fecha) AS anterior,
                   MAX(saldo) OVER (PARTITION BY id_datos_personal ORDER BY fecha
                       ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING) AS maximo
            FROM saldos
        ), eventos AS (
            SELECT *, CASE
                WHEN anterior <= 0 AND saldo > 0 AND COALESCE(maximo, 0) <= 0 THEN 'INGRESO'
                WHEN anterior <= 0 AND saldo > 0 THEN 'REINGRESO'
                WHEN anterior > 0 AND saldo <= 0 THEN 'SALIDA'
                ELSE 'SIN_CAMBIO' END AS tipo
            FROM historial
        )
        """;

    public List<Map<String, Object>> evolucion(LocalDate inicio, LocalDate fin,
                                                List<Integer> agencias) {
        return jdbc.queryForList(HISTORIAL + """
            , diario AS (
                SELECT fecha, SUM(neto) AS neto,
                    COUNT(*) FILTER (WHERE tipo = 'INGRESO') AS ingresos,
                    COUNT(*) FILTER (WHERE tipo = 'REINGRESO') AS reingresos,
                    COUNT(*) FILTER (WHERE tipo = 'SALIDA') AS salidas
                FROM eventos GROUP BY fecha
            ), base AS (
                SELECT COALESCE(SUM(neto), 0) AS saldo,
                       COALESCE(SUM(ingresos + reingresos - salidas), 0) AS asociados
                FROM diario WHERE fecha <= :inicio
            ), calendario AS (
                SELECT generate_series(CAST(:inicio AS date), CAST(:fin AS date),
                                       INTERVAL '1 day')::date AS fecha
            )
            SELECT c.fecha,
                b.saldo + SUM(COALESCE(d.neto, 0)) OVER (ORDER BY c.fecha) AS saldo,
                b.asociados + SUM(COALESCE(d.ingresos, 0) + COALESCE(d.reingresos, 0)
                                  - COALESCE(d.salidas, 0)) OVER (ORDER BY c.fecha) AS asociados,
                COALESCE(d.ingresos, 0) AS ingresos,
                COALESCE(d.reingresos, 0) AS reingresos,
                COALESCE(d.salidas, 0) AS salidas
            FROM calendario c CROSS JOIN base b
            LEFT JOIN diario d ON d.fecha = c.fecha AND c.fecha > :inicio
            ORDER BY c.fecha
            """, Map.of("inicio", inicio, "fin", fin, "agencias", agencias));
    }

    public List<Map<String, Object>> detalle(LocalDate inicio, LocalDate fin,
                                              List<Integer> agencias) {
        return jdbc.queryForList(HISTORIAL + """
            , seleccion AS (
                SELECT id_datos_personal, fecha, saldo, anterior, tipo
                FROM eventos WHERE fecha > :inicio AND tipo <> 'SIN_CAMBIO'
                UNION ALL
                SELECT id_datos_personal, CAST(:fin AS date), saldo, saldo, 'BASE SOCIAL'
                FROM (SELECT DISTINCT ON (id_datos_personal) id_datos_personal, saldo
                      FROM eventos ORDER BY id_datos_personal, fecha DESC) ultimo
                WHERE saldo > 0
            )
            SELECT s.fecha, s.tipo, s.saldo, s.anterior, h.documento,
                   CONCAT_WS(' ', h.nombres, h.primer_apellido, h.segundo_apellido) AS nombre,
                   h.direccion_residencia, h.barrio, h.ciudad_residencia,
                   h.nombre_zona, h.nombre_sub_zona, h.telefono,
                   h.celular_uno, h.celular_dos, h.correo_personal
            FROM seleccion s
            LEFT JOIN LATERAL (
                SELECT * FROM reporting.vw_hoja_vida_general_total_reciente h
                WHERE h.id_datos_personal = s.id_datos_personal
                ORDER BY h.fecha_actualizacion DESC NULLS LAST LIMIT 1
            ) h ON TRUE
            ORDER BY s.fecha, s.tipo, h.documento
            """, Map.of("inicio", inicio, "fin", fin, "agencias", agencias));
    }

    public String agencia(List<Integer> agencias) {
        return jdbc.queryForObject("""
            SELECT STRING_AGG(codigo_agencia || ' - ' || nombre_agencia, ', ' ORDER BY codigo_agencia)
            FROM general.datos_agencias WHERE id_agencia IN (:agencias)
            """, Map.of("agencias", agencias), String.class);
    }
}
