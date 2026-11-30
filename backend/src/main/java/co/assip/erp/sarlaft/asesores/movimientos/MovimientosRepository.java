package co.assip.erp.sarlaft.asesores.movimientos;

import co.assip.erp.sarlaft.asesores.movimientos.dto.AgenciaMovimientosDTO;
import co.assip.erp.sarlaft.asesores.movimientos.dto.MovimientoAsesorDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class MovimientosRepository {
    private final JdbcTemplate jdbc;

    public List<AgenciaMovimientosDTO> agenciasAutorizadas(List<Integer> agencias) {
        if (agencias == null || agencias.isEmpty()) return List.of();
        String sql = """
                SELECT id_agencia, codigo_agencia, nombre_agencia
                FROM general.datos_agencias
                WHERE id_agencia = ANY (?::integer[])
                ORDER BY codigo_agencia
                """;
        return jdbc.query(con -> {
            var ps = con.prepareStatement(sql);
            ps.setArray(1, con.createArrayOf("integer", agencias.toArray(new Integer[0])));
            return ps;
        }, (rs, i) -> new AgenciaMovimientosDTO(
                rs.getInt("id_agencia"), rs.getString("codigo_agencia"), rs.getString("nombre_agencia")));
    }

    /** Cada registro fuente se conserva individualmente; no se agrupan operaciones. */
    public List<MovimientoAsesorDTO> consultar(LocalDate desde, LocalDate hasta,
                                                List<Integer> agencias, BigDecimal minimo) {
        if (agencias == null || agencias.isEmpty()) {
            throw new SecurityException("No tiene agencias autorizadas.");
        }
        String sql = BASE_SQL + DETAIL_SQL;
        return jdbc.query(con -> {
            var ps = con.prepareStatement(sql);
            bind(ps, con, desde, hasta, agencias, minimo);
            return ps;
        }, this::mapMovimiento);
    }

    private static final String BASE_SQL = """

                WITH movimientos AS (
                    SELECT v.id_agencia, v.id_datos_personal,
                           'DEPOSITOS'::text AS producto,
                           TRIM(v.codigo_cuenta)::text AS codigo,
                           v.fecha_movimiento AS fecha,
                           CASE WHEN TRIM(f.codigo_forma) = '06'
                                THEN 'TARJETAS' ELSE 'LIBRETAS' END AS canal,
                           COALESCE(v.nombre_tipo_movimiento, TRIM(v.tipo_movimiento))::text AS tipo_movimiento,
                           COALESCE(v.valor_debito, 0)::numeric AS debito,
                           COALESCE(v.valor_credito, 0)::numeric AS credito,
                           v.id_extracto_cuenta_ahorro::bigint AS id_origen,
                           1 AS orden_producto
                    FROM depositos.vw_extracto_cuentas_persona_total v
                    JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = v.id_forma_ahorro
                    WHERE v.fecha_movimiento BETWEEN ?::date AND ?::date
                      AND v.id_agencia = ANY (?::integer[])
                      AND COALESCE(v.valor_debito, 0) + COALESCE(v.valor_credito, 0) >= ?::numeric

                    UNION ALL
                    SELECT c.id_agencia, c.id_datos_personal,
                           'CDAT', TRIM(c.codigo_cdat), e.fecha_movimiento,
                           'CONTABLE', COALESCE(TRIM(t.descripcion), TRIM(e.tipo_movimiento)),
                           COALESCE(e.valor_debito, 0), COALESCE(e.valor_credito, 0),
                           e.id_extracto_cuenta_cdat, 2
                    FROM cdat.extractos_cuentas_cdats e
                    JOIN cdat.cuentas_cdats c ON c.id_cuenta_cdat = e.id_cuenta_cdat
                    LEFT JOIN cdat.tipos_movimientos_cdats t
                           ON TRIM(t.codigo_movimiento) = TRIM(e.tipo_movimiento)
                    WHERE e.fecha_movimiento BETWEEN ?::date AND ?::date
                      AND c.id_agencia = ANY (?::integer[])

                    UNION ALL
                    SELECT c.id_agencia, c.id_datos_personal,
                           'CARTERA', TRIM(c.pagare_cartera), c.fecha_desembolso,
                           CASE WHEN TRIM(l.codigo_linea_credito) = '10'
                                THEN 'TARJETAS' ELSE 'CONTABLE' END,
                           'COLOCACION', COALESCE(c.valor_inicial_credito, 0), 0::numeric,
                           c.id_cartera_credito::bigint, 3
                    FROM cartera.carteras_creditos c
                    JOIN cartera.lineas_creditos l ON l.id_linea_credito = c.id_linea_credito
                    WHERE c.fecha_desembolso BETWEEN ?::date AND ?::date
                      AND c.id_agencia = ANY (?::integer[])

                    UNION ALL
                    SELECT c.id_agencia, c.id_datos_personal,
                           'CARTERA', TRIM(c.pagare_cartera), e.fecha_pago,
                           'CONTABLE', 'PAGO CUOTAS', 0::numeric,
                           e.valor_capital, e.id_extracto_cartera::bigint, 4
                    FROM cartera.extractos_cartera e
                    JOIN cartera.carteras_creditos c ON c.id_cartera_credito = e.id_cartera_credito
                    WHERE e.fecha_pago BETWEEN ?::date AND ?::date
                      AND c.id_agencia = ANY (?::integer[])
                      AND TRIM(e.estado) = 'A'
                      AND COALESCE(e.valor_capital, 0) <> 0
                )
                """;
    private static final String DETAIL_SQL = """
                SELECT COALESCE(a.nombre_agencia, '') AS agencia,
                       COALESCE(p.tipo_documento, '') AS tipo,
                       COALESCE(p.documento, '') AS documento,
                       m.producto, m.codigo, m.fecha, m.canal, m.tipo_movimiento,
                       m.debito, m.credito
                FROM movimientos m
                LEFT JOIN (
                    SELECT DISTINCT ON (id_datos_personal)
                           id_datos_personal, tipo_documento, documento
                    FROM reporting.vw_hoja_vida_general_total_reciente
                    ORDER BY id_datos_personal
                ) p ON p.id_datos_personal = m.id_datos_personal
                LEFT JOIN general.datos_agencias a ON a.id_agencia = m.id_agencia
                ORDER BY m.fecha, m.orden_producto, m.id_origen
                                """;

    private void bind(java.sql.PreparedStatement ps, java.sql.Connection con,
                      LocalDate desde, LocalDate hasta, List<Integer> agencias,
                      BigDecimal minimo) throws java.sql.SQLException {
        int i = 1;
        for (int grupo = 0; grupo < 4; grupo++) {
            ps.setDate(i++, Date.valueOf(desde));
            ps.setDate(i++, Date.valueOf(hasta));
            ps.setArray(i++, con.createArrayOf("integer", agencias.toArray(new Integer[0])));
            if (grupo == 0) ps.setBigDecimal(i++, minimo);
        }
    }

    private MovimientoAsesorDTO mapMovimiento(java.sql.ResultSet rs, int i) throws java.sql.SQLException {

            BigDecimal debito = rs.getBigDecimal("debito");
            BigDecimal credito = rs.getBigDecimal("credito");
            return new MovimientoAsesorDTO(
                    rs.getString("agencia"), rs.getString("tipo"), rs.getString("documento"),
                    rs.getString("producto"), rs.getString("codigo"),
                    rs.getDate("fecha").toLocalDate(), rs.getString("canal"),
                    rs.getString("tipo_movimiento"), debito,
                    debito.signum() == 0 ? 0 : 1, credito,
                    credito.signum() == 0 ? 0 : 1);
    }

    public co.assip.erp.sarlaft.asesores.movimientos.dto.MovimientosResumenDTO resumen(
            LocalDate desde, LocalDate hasta, List<Integer> agencias, BigDecimal minimo,
            int pagina, int tamano) {
        if (agencias == null || agencias.isEmpty()) throw new SecurityException("Sin agencias autorizadas.");
        String totalesSql = BASE_SQL + """
                SELECT COUNT(*) AS total_movimientos,
                       COUNT(DISTINCT id_datos_personal) AS total_asociados,
                       COALESCE(SUM(debito), 0) AS total_debitos,
                       COALESCE(SUM(credito), 0) AS total_creditos
                FROM movimientos
                """;
        var total = jdbc.query(con -> {
            var ps = con.prepareStatement(totalesSql);
            bind(ps, con, desde, hasta, agencias, minimo);
            return ps;
        }, rs -> {
            rs.next();
            return new co.assip.erp.sarlaft.asesores.movimientos.dto.MovimientosResumenDTO(
                    rs.getLong("total_movimientos"), rs.getLong("total_asociados"),
                    rs.getBigDecimal("total_debitos"), rs.getBigDecimal("total_creditos"), java.util.List.of());
        });
        if (total.totalMovimientos() == 0) return total;
        String paginaSql = BASE_SQL + DETAIL_SQL.replace(
                "FROM movimientos m", "FROM (SELECT * FROM movimientos ORDER BY fecha, orden_producto, id_origen LIMIT ? OFFSET ?) m");
        var items = jdbc.query(con -> {
            var ps = con.prepareStatement(paginaSql);
            bind(ps, con, desde, hasta, agencias, minimo);
            ps.setInt(14, tamano);
            ps.setLong(15, (long)(pagina - 1) * tamano);
            return ps;
        }, this::mapMovimiento);
        return new co.assip.erp.sarlaft.asesores.movimientos.dto.MovimientosResumenDTO(
                total.totalMovimientos(), total.totalAsociados(),
                total.totalDebitos(), total.totalCreditos(), items);
    }
}
