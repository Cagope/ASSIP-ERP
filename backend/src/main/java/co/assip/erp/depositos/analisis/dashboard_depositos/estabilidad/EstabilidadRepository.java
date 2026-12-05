package co.assip.erp.depositos.analisis.dashboard_depositos.estabilidad;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class EstabilidadRepository {
    private final NamedParameterJdbcTemplate jdbc;

    // El corte inicial incluye todos los movimientos históricos hasta ese día.
    public List<Map<String, Object>> diario(LocalDate inicio, LocalDate fin,
                                           List<Integer> agencias) {
        return jdbc.queryForList("""
            WITH formas AS (
                SELECT TRIM(f.codigo_forma) AS codigo,
                       MIN(TRIM(f.nombre_forma)) AS nombre
                FROM depositos.formas_ahorro f
                GROUP BY TRIM(f.codigo_forma)
            ), movimientos AS (
                SELECT TRIM(f.codigo_forma) AS codigo,
                       GREATEST(e.fecha_movimiento::date, CAST(:inicio AS date)) AS fecha,
                       SUM(COALESCE(e.valor_credito, 0)) AS entradas,
                       SUM(COALESCE(e.valor_debito, 0)) AS salidas,
                       COUNT(*) AS cantidad
                FROM depositos.cuentas_ahorro c
                JOIN depositos.formas_ahorro f USING (id_forma_ahorro)
                JOIN depositos.extractos_cuentas_ahorros e USING (id_cuenta_ahorro)
                WHERE c.id_agencia IN (:agencias)
                  AND e.fecha_movimiento < CAST(:fin AS date) + 1
                GROUP BY 1, 2
            ), calendario AS (
                SELECT generate_series(CAST(:inicio AS date), CAST(:fin AS date),
                                       INTERVAL '1 day')::date AS fecha
            )
            SELECT f.codigo, f.nombre, c.fecha,
                   SUM(COALESCE(m.entradas, 0) - COALESCE(m.salidas, 0))
                       OVER (PARTITION BY f.codigo ORDER BY c.fecha) AS saldo,
                   CASE WHEN c.fecha > :inicio THEN COALESCE(m.entradas, 0) ELSE 0 END AS entradas,
                   CASE WHEN c.fecha > :inicio THEN COALESCE(m.salidas, 0) ELSE 0 END AS salidas,
                   CASE WHEN c.fecha > :inicio THEN COALESCE(m.cantidad, 0) ELSE 0 END AS cantidad
            FROM formas f CROSS JOIN calendario c
            LEFT JOIN movimientos m ON m.codigo = f.codigo AND m.fecha = c.fecha
            ORDER BY f.codigo, c.fecha
            """, Map.of("inicio", inicio, "fin", fin, "agencias", agencias));
    }

    public String agencia(List<Integer> agencias) {
        return jdbc.queryForObject("""
            SELECT STRING_AGG(codigo_agencia || ' - ' || nombre_agencia, ', ' ORDER BY codigo_agencia)
            FROM general.datos_agencias WHERE id_agencia IN (:agencias)
            """, Map.of("agencias", agencias), String.class);
    }
}
