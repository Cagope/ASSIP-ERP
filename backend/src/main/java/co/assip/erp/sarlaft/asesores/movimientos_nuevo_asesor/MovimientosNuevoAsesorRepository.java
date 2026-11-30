package co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor;

import co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor.dto.AgenciaMovimientosNuevoAsesorDTO;
import co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor.dto.MovimientoNuevoAsesorDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class MovimientosNuevoAsesorRepository {
    private final JdbcTemplate jdbc;

    public List<AgenciaMovimientosNuevoAsesorDTO> agenciasAutorizadas(List<Integer> agencias) {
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
        }, (rs, i) -> new AgenciaMovimientosNuevoAsesorDTO(
                rs.getInt("id_agencia"), rs.getString("codigo_agencia"), rs.getString("nombre_agencia")));
    }

    /** Cada registro fuente se conserva individualmente; no se agrupan operaciones. */
    public List<MovimientoNuevoAsesorDTO> consultar(LocalDate desde, LocalDate hasta,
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


    /** Datos adicionales del Excel: una fila por movimiento, sin dependencia de otros informes. */
    public List<java.util.Map<String, Object>> consultarExcel(LocalDate desde, LocalDate hasta,
            List<Integer> agencias, BigDecimal minimo) {
        if (agencias == null || agencias.isEmpty()) throw new SecurityException("Sin agencias autorizadas.");
        String sql = BASE_SQL + """
                , hv AS (
                    SELECT DISTINCT ON (id_datos_personal) *
                    FROM reporting.vw_hoja_vida_general_total_reciente
                    ORDER BY id_datos_personal
                ), vinculacion AS (
                    SELECT c.id_datos_personal, MIN(c.fecha_apertura_cuenta) AS fecha_apertura
                    FROM depositos.cuentas_ahorro c
                    JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = c.id_forma_ahorro
                    WHERE TRIM(f.codigo_forma) = '01'
                    GROUP BY c.id_datos_personal
                )
                SELECT m.id_agencia, m.id_datos_personal, m.producto, m.codigo,
                       m.fecha, m.canal, m.tipo_movimiento, m.debito, m.credito,
                       m.id_origen, m.orden_producto, m.medio, m.soporte,
                       a.nombre_agencia AS oficina,
                       h.tipo_documento, h.documento, h.primer_apellido,
                       h.segundo_apellido, h.nombres, h.codigo_genero, h.tipo_persona,
                       h.fecha_nacimiento, h.asociado_peps, h.nombre_ocupacion,
                       h.valor_salario,
                       (COALESCE(h.valor_pension,0) + COALESCE(h.ingresos_arriendo,0)
                        + COALESCE(h.ingresos_comisiones,0) + COALESCE(h.otros_ingresos,0)) AS otros_ingresos,
                       (COALESCE(h.egresos_familiares,0) + COALESCE(h.egresos_arriendo,0)
                        + COALESCE(h.egresos_credito,0) + COALESCE(h.otros_egresos,0)) AS egresos,
                       h.total_activos, h.total_pasivos, h.nombre_tipo_vivienda,
                       h.direccion_residencia, h.ciudad_residencia, h.estrato_social,
                       h.nombre_escolaridad, h.nombre_estado_civil, h.nombre_actividad_dian,
                       h.cabeza_familia, h.fecha_actualizacion, v.fecha_apertura,
                       dp.personas_a_cargo AS numero_personas_cargo
                FROM movimientos m
                LEFT JOIN hv h ON h.id_datos_personal = m.id_datos_personal
                LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal = m.id_datos_personal
                LEFT JOIN vinculacion v ON v.id_datos_personal = m.id_datos_personal
                LEFT JOIN general.datos_agencias a ON a.id_agencia = m.id_agencia
                ORDER BY m.fecha, m.orden_producto, m.id_origen
                """;
        return jdbc.query(con -> {
            var ps = con.prepareStatement(sql);
            bind(ps, con, desde, hasta, agencias, minimo);
            return ps;
        }, new org.springframework.jdbc.core.ColumnMapRowMapper());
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
                           1 AS orden_producto,
                           CASE WHEN TRIM(v.tipo_movimiento) = '881' THEN 'CHEQUE'
                                WHEN TRIM(v.tipo_movimiento) IN ('001', '551') THEN 'EFECTIVO'
                                ELSE 'CONTABLE' END AS medio,
                           TRIM(v.numero_comprobante)::text AS soporte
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
                           e.id_extracto_cuenta_cdat, 2,
                           'CONTABLE'::text, TRIM(e.numero_comprobante)::text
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
                           c.id_cartera_credito::bigint, 3,
                           'CONTABLE'::text, NULL::text
                    FROM cartera.carteras_creditos c
                    JOIN cartera.lineas_creditos l ON l.id_linea_credito = c.id_linea_credito
                    WHERE c.fecha_desembolso BETWEEN ?::date AND ?::date
                      AND c.id_agencia = ANY (?::integer[])

                    UNION ALL
                    SELECT c.id_agencia, c.id_datos_personal,
                           'CARTERA', TRIM(c.pagare_cartera), e.fecha_pago,
                           'CONTABLE', 'PAGO CUOTAS', 0::numeric,
                           e.valor_capital, e.id_extracto_cartera::bigint, 4,
                           CASE WHEN COALESCE(e.pago_efectivo, 0) <> 0 THEN 'EFECTIVO'
                                WHEN COALESCE(e.pago_cheques, 0) <> 0 THEN 'CHEQUE'
                                WHEN COALESCE(e.pago_notas, 0) <> 0 THEN 'AHORROS'
                                WHEN COALESCE(e.pago_consignacion, 0) <> 0 THEN 'BANCOS'
                                ELSE 'CONTABLE' END,
                           TRIM(e.numero_comprobante)::text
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

    private MovimientoNuevoAsesorDTO mapMovimiento(java.sql.ResultSet rs, int i) throws java.sql.SQLException {

            BigDecimal debito = rs.getBigDecimal("debito");
            BigDecimal credito = rs.getBigDecimal("credito");
            return new MovimientoNuevoAsesorDTO(
                    rs.getString("agencia"), rs.getString("tipo"), rs.getString("documento"),
                    rs.getString("producto"), rs.getString("codigo"),
                    rs.getDate("fecha").toLocalDate(), rs.getString("canal"),
                    rs.getString("tipo_movimiento"), debito,
                    debito.signum() == 0 ? 0 : 1, credito,
                    credito.signum() == 0 ? 0 : 1);
    }

    public co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor.dto.MovimientosNuevoAsesorResumenDTO resumen(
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
            return new co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor.dto.MovimientosNuevoAsesorResumenDTO(
                    rs.getLong("total_movimientos"), rs.getLong("total_asociados"),
                    rs.getBigDecimal("total_debitos"), rs.getBigDecimal("total_creditos"), java.util.List.of());
        });
        if (total.totalMovimientosNuevoAsesor() == 0) return total;
        String paginaSql = BASE_SQL + DETAIL_SQL.replace(
                "FROM movimientos m", "FROM (SELECT * FROM movimientos ORDER BY fecha, orden_producto, id_origen LIMIT ? OFFSET ?) m");
        var items = jdbc.query(con -> {
            var ps = con.prepareStatement(paginaSql);
            bind(ps, con, desde, hasta, agencias, minimo);
            ps.setInt(14, tamano);
            ps.setLong(15, (long)(pagina - 1) * tamano);
            return ps;
        }, this::mapMovimiento);
        return new co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor.dto.MovimientosNuevoAsesorResumenDTO(
                total.totalMovimientosNuevoAsesor(), total.totalAsociados(),
                total.totalDebitos(), total.totalCreditos(), items);
    }
}
