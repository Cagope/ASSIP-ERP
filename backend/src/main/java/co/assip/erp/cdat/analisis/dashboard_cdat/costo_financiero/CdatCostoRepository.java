package co.assip.erp.cdat.analisis.dashboard_cdat.costo_financiero;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CdatCostoRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public record Saldo(BigDecimal capital, BigDecimal ponderado) {}
    public record Interes(BigDecimal valor, String fuente) {}

    public String nombre(int agencia) {
        return jdbc.queryForObject("SELECT nombre_agencia FROM general.datos_agencias WHERE id_agencia = :agencia",
                new MapSqlParameterSource("agencia", agencia), String.class);
    }

    public Saldo saldo(int agencia, LocalDate fecha, boolean actual) {
        var p = new MapSqlParameterSource("agencia", agencia).addValue("fecha", fecha);
        if (!actual) {
            Integer n = jdbc.queryForObject("""
                    SELECT COUNT(*) FROM cdat.cierres_mensuales_cdats
                    WHERE id_agencia = :agencia AND fecha_corte = :fecha AND estado = 'GENERADO'
                    """, p, Integer.class);
            if (n == null || n != 1) return null;
        }
        String sql = actual ? """
                SELECT COALESCE(SUM(saldo_actual_cdat),0) capital,
                       COALESCE(SUM(saldo_actual_cdat * tasa_nominal_anual),0) ponderado
                FROM cdat.cuentas_cdats
                WHERE id_agencia = :agencia AND estado_cdat = 'A'
                """ : """
                SELECT COALESCE(SUM(d.saldo_actual_cdat),0) capital,
                       COALESCE(SUM(d.saldo_actual_cdat * d.tasa_nominal_anual),0) ponderado
                FROM cdat.cierres_mensuales_cdats c
                JOIN cdat.cierres_mensuales_cdats_detalle d
                  ON d.id_cierre_mensual_cdat = c.id_cierre_mensual_cdat AND d.id_agencia = c.id_agencia
                WHERE c.id_agencia = :agencia AND c.fecha_corte = :fecha
                  AND c.estado = 'GENERADO' AND d.estado_cdat = 'A'
                """;
        return jdbc.queryForObject(sql, p, (rs, i) -> new Saldo(rs.getBigDecimal("capital"), rs.getBigDecimal("ponderado")));
    }

    // Preferir movimientos por certificado y mes; no sumar dos fuentes para el mismo certificado.
    public Interes interes(int agencia, LocalDate inicio, LocalDate fin) {
        var p = new MapSqlParameterSource("agencia", agencia).addValue("inicio", inicio)
                .addValue("fin", fin).addValue("anio", inicio.getYear()).addValue("mes", inicio.getMonthValue());
        return jdbc.queryForObject("""
                WITH movimientos AS (
                    SELECT e.id_cuenta_cdat, SUM(e.valor_credito - e.valor_debito) valor,
                           SUM(e.valor_credito) credito
                    FROM cdat.extractos_cuentas_cdats e
                    JOIN cdat.cuentas_cdats c ON c.id_cuenta_cdat = e.id_cuenta_cdat
                    WHERE c.id_agencia = :agencia AND e.tipo_movimiento = '005'
                      AND e.fecha_movimiento BETWEEN :inicio AND :fin
                    GROUP BY e.id_cuenta_cdat
                ), causaciones AS (
                    SELECT d.id_cuenta_cdat, SUM(d.valor_interes) valor
                    FROM cdat.causaciones_mensuales_intereses c
                    JOIN cdat.causaciones_mensuales_intereses_detalle d
                      ON d.id_causacion_mensual_interes = c.id_causacion_mensual_interes
                    WHERE c.id_agencia = :agencia AND c.anio = :anio AND c.mes = :mes
                      AND c.estado = 'GENERADO' AND c.fecha_corte <= :fin
                    GROUP BY d.id_cuenta_cdat
                ), combinado AS (
                    SELECT CASE WHEN m.credito > 0 THEN m.valor
                                ELSE COALESCE(c.valor,0) + COALESCE(m.valor,0) END valor,
                           m.id_cuenta_cdat IS NOT NULL movimiento,
                           c.id_cuenta_cdat IS NOT NULL AND COALESCE(m.credito,0) = 0 AND c.valor <> 0 causacion
                    FROM movimientos m FULL JOIN causaciones c USING (id_cuenta_cdat)
                )
                SELECT SUM(valor) valor, COUNT(*) FILTER (WHERE movimiento) movimientos,
                       COUNT(*) FILTER (WHERE causacion) causaciones FROM combinado
                """, p, (rs, i) -> {
                    long m = rs.getLong("movimientos");
                    long c = rs.getLong("causaciones");
                    return new Interes(rs.getBigDecimal("valor"), m > 0 && c > 0 ? "MIXTA - REVISAR"
                            : m > 0 ? "EXTRACTOS" : c > 0 ? "CAUSACIONES" : "S/D");
                });
    }
}
