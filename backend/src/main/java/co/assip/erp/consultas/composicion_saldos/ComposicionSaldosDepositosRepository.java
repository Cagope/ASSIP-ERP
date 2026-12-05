package co.assip.erp.consultas.composicion_saldos;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class ComposicionSaldosDepositosRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> consultar(LocalDate corte, List<Integer> agencias) {
        return jdbc.queryForList("""
            WITH cuentas AS (
                SELECT c.id_cuenta_ahorro, c.id_datos_personal, c.id_agencia,
                       TRIM(f.codigo_forma) AS codigo, f.nombre_forma,
                       COALESCE(SUM(e.valor_credito), 0) -
                       COALESCE(SUM(e.valor_debito), 0) AS saldo
                FROM depositos.cuentas_ahorro c
                JOIN depositos.formas_ahorro f USING (id_forma_ahorro)
                LEFT JOIN depositos.extractos_cuentas_ahorros e
                    ON e.id_cuenta_ahorro = c.id_cuenta_ahorro
                   AND e.fecha_movimiento < CAST(:corte AS date) + 1
                WHERE c.fecha_apertura_cuenta <= :corte
                  AND c.id_agencia IN (:agencias)
                GROUP BY c.id_cuenta_ahorro, c.id_datos_personal,
                         c.id_agencia, f.codigo_forma, f.nombre_forma
            ), aportantes AS (
                SELECT id_datos_personal FROM cuentas WHERE codigo = '01'
                GROUP BY id_datos_personal HAVING SUM(saldo) > 0
            )
            SELECT c.id_datos_personal, c.codigo, c.nombre_forma,
                   STRING_AGG(DISTINCT a.codigo_agencia, ', ' ORDER BY a.codigo_agencia) AS codigo_agencia,
                   STRING_AGG(DISTINCT a.nombre_agencia, ', ' ORDER BY a.nombre_agencia) AS nombre_agencia,
                   SUM(c.saldo) AS saldo,
                   COUNT(*) FILTER (WHERE c.saldo <> 0) AS productos
            FROM cuentas c JOIN aportantes p USING (id_datos_personal)
            JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
            GROUP BY c.id_datos_personal, c.codigo, c.nombre_forma
            HAVING SUM(c.saldo) > 0
            ORDER BY c.codigo, c.id_datos_personal
            """, Map.of("corte", corte, "agencias", agencias));
    }
}
