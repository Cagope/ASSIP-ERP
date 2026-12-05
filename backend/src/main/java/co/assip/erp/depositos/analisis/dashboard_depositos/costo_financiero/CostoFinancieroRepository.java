package co.assip.erp.depositos.analisis.dashboard_depositos.costo_financiero;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class CostoFinancieroRepository {
    private final NamedParameterJdbcTemplate jdbc;

    // Se acumula la historia anterior al período en el primer día.
    // Los intereses y retenciones solo corresponden al período solicitado.
    public List<Map<String, Object>> diario(LocalDate inicio, LocalDate fin,
                                           List<Integer> agencias) {
        return jdbc.queryForList("""
            WITH formas AS (
                SELECT TRIM(codigo_forma) AS codigo,
                       MIN(TRIM(nombre_forma)) AS nombre
                FROM depositos.formas_ahorro
                WHERE id_agencia IN (:agencias)
                  AND TRIM(codigo_forma) <> '01'
                GROUP BY TRIM(codigo_forma)
            ), movimientos AS (
                SELECT TRIM(f.codigo_forma) AS codigo,
                       GREATEST(e.fecha_movimiento::date, CAST(:inicio AS date)) AS fecha,
                       SUM(COALESCE(e.valor_credito, 0) - COALESCE(e.valor_debito, 0)) AS neto,
                       SUM(CASE WHEN e.tipo_movimiento = '005'
                                 AND e.fecha_movimiento >= CAST(:inicio AS date)
                           THEN COALESCE(e.valor_credito, 0) - COALESCE(e.valor_debito, 0)
                           ELSE 0 END) AS intereses,
                       SUM(CASE WHEN e.tipo_movimiento = '556'
                                 AND e.fecha_movimiento >= CAST(:inicio AS date)
                           THEN COALESCE(e.valor_debito, 0) - COALESCE(e.valor_credito, 0)
                           ELSE 0 END) AS retencion
                FROM depositos.cuentas_ahorro c
                JOIN depositos.formas_ahorro f USING (id_forma_ahorro)
                JOIN depositos.extractos_cuentas_ahorros e USING (id_cuenta_ahorro)
                WHERE c.id_agencia IN (:agencias)
                  AND TRIM(f.codigo_forma) <> '01'
                  AND e.fecha_movimiento < CAST(:fin AS date) + 1
                GROUP BY 1, 2
            ), calendario AS (
                SELECT generate_series(CAST(:inicio AS date), CAST(:fin AS date),
                                       INTERVAL '1 day')::date AS fecha
            )
            SELECT f.codigo, f.nombre, c.fecha,
                   SUM(COALESCE(m.neto, 0)) OVER (
                       PARTITION BY f.codigo ORDER BY c.fecha
                   ) AS saldo,
                   COALESCE(m.intereses, 0) AS intereses,
                   COALESCE(m.retencion, 0) AS retencion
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
