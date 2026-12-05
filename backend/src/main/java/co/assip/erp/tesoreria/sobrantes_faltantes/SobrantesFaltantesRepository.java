package co.assip.erp.tesoreria.sobrantes_faltantes;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class SobrantesFaltantesRepository {

    private final JdbcTemplate jdbcTemplate;

    public record Cajero(Integer idDatosPersonal, String documento, String nombre) {}

    // Resolver únicamente una asignación activa e inequívoca de la jornada.
    public Cajero obtenerCajero(Long idCaja, LocalDate fecha) {
        List<Cajero> cajeros = jdbcTemplate.query("""
                SELECT DISTINCT u.id_datos_personal, dp.documento, u.nombre_completo
                FROM cajas.cajas_usuarios cu
                JOIN seguridad.usuarios u ON u.id_usuario = cu.id_usuario
                JOIN hoja_vida.datos_personales dp
                    ON dp.id_datos_personal = u.id_datos_personal
                WHERE cu.id_caja = ?
                  AND cu.fecha_jornada = ?
                  AND cu.estado = 'ACTIVA'
                """, (rs, i) -> new Cajero(rs.getInt(1), rs.getString(2), rs.getString(3)),
                idCaja, fecha);
        return cajeros.size() == 1 ? cajeros.get(0) : null;
    }

    public record CajaTrasladoAbierta(
            Long idCaja,
            Integer idAgencia,
            String codigoCaja,
            String nombreCaja,
            String tipoCaja,
            Long idProvision,
            LocalDate fechaContable,
            BigDecimal efectivoDisponible,
            @com.fasterxml.jackson.annotation.JsonProperty("cajero") Cajero cajero
    ) {
    }

    public List<CajaTrasladoAbierta> listarCajasTrasladoAbiertas(
            Integer idAgencia,
            LocalDate fechaContable
    ) {
        String sql = """
            SELECT
                c.id_caja,
                c.id_agencia,
                c.codigo_caja,
                c.descripcion AS nombre_caja,
                c.tipo_caja,
                p.id_provision,
                p.fecha_contable,
                cajero.id_datos_personal AS cajero_id,
                cajero.documento AS cajero_documento,
                cajero.nombre_completo AS cajero_nombre,
                COALESCE(p.efectivo_inicio, 0)
                + COALESCE((
                    SELECT SUM(CASE
                        WHEN m.naturaleza = 'INGRESO' THEN m.valor
                        WHEN m.naturaleza = 'EGRESO' THEN -m.valor
                        ELSE 0
                    END)
                    FROM cajas.movimientos_caja m
                    WHERE m.id_provision = p.id_provision
                      AND m.estado = 'REGISTRADO'
                      AND m.medio_pago = 'EFECTIVO'
                ), 0) AS efectivo_disponible
            FROM cajas.cajas c
            INNER JOIN cajas.provisiones_diarias p
                ON p.id_caja = c.id_caja
               AND p.fecha_contable = ?
               AND p.estado = 'ABIERTA'
            INNER JOIN contabilidad.catalogo_cuentas cc
                ON cc.id_catalogo_cuenta = c.id_catalogo_cuenta_caja
            LEFT JOIN LATERAL (
                SELECT asignacion.*
                FROM (
                    SELECT DISTINCT
                        u.id_datos_personal,
                        dp.documento,
                        u.nombre_completo
                    FROM cajas.cajas_usuarios cu
                    INNER JOIN seguridad.usuarios u
                        ON u.id_usuario = cu.id_usuario
                    INNER JOIN hoja_vida.datos_personales dp
                        ON dp.id_datos_personal = u.id_datos_personal
                    WHERE cu.id_caja = c.id_caja
                      AND cu.fecha_jornada = p.fecha_contable
                      AND cu.estado = 'ACTIVA'
                ) asignacion
                WHERE (
                    SELECT COUNT(DISTINCT u2.id_datos_personal)
                    FROM cajas.cajas_usuarios cu2
                    INNER JOIN seguridad.usuarios u2
                        ON u2.id_usuario = cu2.id_usuario
                    WHERE cu2.id_caja = c.id_caja
                      AND cu2.fecha_jornada = p.fecha_contable
                      AND cu2.estado = 'ACTIVA'
                ) = 1
            ) cajero ON TRUE
            WHERE c.id_agencia = ?
              AND c.activa = TRUE
              AND c.permite_efectivo = TRUE
              AND c.tipo_caja IN ('CONTROL', 'OPERATIVA')
              AND cc.id_agencia = c.id_agencia
              AND cc.cuenta_operable = TRUE
            ORDER BY c.tipo_caja, c.codigo_caja
            """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new CajaTrasladoAbierta(
                        rs.getLong("id_caja"),
                        rs.getInt("id_agencia"),
                        rs.getString("codigo_caja"),
                        rs.getString("nombre_caja"),
                        rs.getString("tipo_caja"),
                        rs.getLong("id_provision"),
                        rs.getObject("fecha_contable", LocalDate.class),
                        rs.getBigDecimal("efectivo_disponible"),
                        mapearCajero(rs)
                ),
                fechaContable,
                idAgencia
        );
    }

    // El tercero se obtiene de la misma fila que identifica la provisión.
    private Cajero mapearCajero(ResultSet rs) throws SQLException {
        Integer id = rs.getObject("cajero_id", Integer.class);
        if (id == null) {
            return null;
        }
        return new Cajero(
                id,
                rs.getString("cajero_documento"),
                rs.getString("cajero_nombre")
        );
    }

    public Long insertarMovimientoCaja(
            Long idProvision,
            Long idCaja,
            Long idDepartamentoOperativo,
            Long idOperacionCaja,
            String procesoOrigen,
            String tipoDocumento,
            String numeroDocumento,
            String codigoReferencia,
            String naturaleza,
            String medioPago,
            BigDecimal valor,
            String concepto,
            Integer idUsuario
    ) {

        if (!"INGRESO".equals(naturaleza)
                && !"EGRESO".equals(naturaleza)) {

            throw new IllegalArgumentException(
                    "La naturaleza del movimiento de caja no es válida."
            );
        }

        if (!"EFECTIVO".equals(medioPago)) {

            throw new IllegalArgumentException(
                    "Los ajustes de caja únicamente permiten efectivo."
            );
        }

        if (valor == null
                || valor.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "El valor del movimiento debe ser mayor a cero."
            );
        }

        if (idProvision == null || idCaja == null) {

            throw new IllegalArgumentException(
                    "La provisión y la caja son obligatorias."
            );
        }

        String sql = """
            INSERT INTO cajas.movimientos_caja (
                id_provision,
                id_caja,
                fecha_contable,
                id_departamento_operativo,
                id_operacion_caja,
                modulo_origen,
                proceso_origen,
                tabla_origen,
                id_origen,
                tipo_documento,
                numero_documento,
                codigo_referencia,
                naturaleza,
                medio_pago,
                valor,
                concepto,
                estado,
                fk_seguridad_creacion,
                fk_seguridad_edicion
            )
            SELECT
                p.id_provision,
                p.id_caja,
                p.fecha_contable,
                ?,
                ?,
                'TESORERIA',
                ?,
                NULL,
                NULL,
                ?,
                ?,
                ?,
                ?,
                ?,
                ?,
                ?,
                'REGISTRADO',
                ?,
                ?
            FROM cajas.provisiones_diarias p
            WHERE p.id_provision = ?
              AND p.id_caja = ?
              AND p.estado = 'ABIERTA'
            RETURNING id_movimiento_caja
            """;

        List<Long> ids = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getLong("id_movimiento_caja"),
                idDepartamentoOperativo,
                idOperacionCaja,
                procesoOrigen,
                tipoDocumento,
                numeroDocumento,
                codigoReferencia,
                naturaleza,
                medioPago,
                valor,
                concepto,
                idUsuario,
                idUsuario,
                idProvision,
                idCaja
        );

        if (ids.size() != 1) {

            throw new IllegalStateException(
                    "No fue posible registrar el movimiento en la caja "
                            + idCaja
                            + ". Verifique que la provisión "
                            + idProvision
                            + " permanezca ABIERTA."
            );
        }

        return ids.get(0);
    }

    // =========================================================
    // ASOCIAR COMPROBANTE CONTABLE
    // =========================================================

    public void asociarComprobanteContable(
            Long idMovimientoCaja,
            String tipoComprobante,
            String numeroComprobante,
            Integer idUsuario
    ) {

        String sql = """
            UPDATE cajas.movimientos_caja
            SET
                tipo_comprobante = ?,
                numero_comprobante = ?,
                fk_seguridad_edicion = ?,
                fecha_edicion = CURRENT_TIMESTAMP
            WHERE id_movimiento_caja = ?
              AND estado = 'REGISTRADO'
              AND tipo_comprobante IS NULL
              AND numero_comprobante IS NULL
            """;

        int actualizados = jdbcTemplate.update(
                sql,
                tipoComprobante,
                numeroComprobante,
                idUsuario,
                idMovimientoCaja
        );

        if (actualizados != 1) {

            throw new IllegalStateException(
                    "No fue posible asociar el comprobante al movimiento "
                            + idMovimientoCaja
                            + ". Verifique que no tenga un comprobante previo."
            );
        }
    }

    public record CajaEfectivoDisponible(
            Long idCaja,
            Integer idAgencia,
            String codigoCaja,
            String nombreCaja,
            Integer idCuentaContableCaja,
            String codigoCuentaContableCaja,
            String nombreCuentaContableCaja,
            Long idProvision,
            LocalDate fechaContable
    ) {
    }

    private CajaEfectivoDisponible mapCaja(
            ResultSet rs
    ) throws SQLException {

        return new CajaEfectivoDisponible(
                rs.getLong("id_caja"),
                rs.getInt("id_agencia"),
                rs.getString("codigo_caja"),
                rs.getString("nombre_caja"),
                rs.getInt("id_catalogo_cuenta_caja"),
                rs.getString("codigo_cuenta_caja"),
                rs.getString("nombre_cuenta_caja"),
                rs.getLong("id_provision"),
                rs.getObject("fecha_contable", LocalDate.class)
        );
    }

    public CajaEfectivoDisponible obtenerCajaConProvisionAbiertaConLock(
            Long idCaja,
            Integer idAgencia,
            LocalDate fechaContable
    ) {

        String sql = """
            SELECT
                c.id_caja,
                c.id_agencia,
                c.codigo_caja,
                c.descripcion AS nombre_caja,
                c.id_catalogo_cuenta_caja,
                cc.codigo_cuenta AS codigo_cuenta_caja,
                cc.nombre_cuenta AS nombre_cuenta_caja,
                p.id_provision,
                p.fecha_contable
            FROM cajas.provisiones_diarias p
            INNER JOIN cajas.cajas c
                ON c.id_caja = p.id_caja
            INNER JOIN contabilidad.catalogo_cuentas cc
                ON cc.id_catalogo_cuenta = c.id_catalogo_cuenta_caja
            WHERE p.id_caja = ?
              AND p.fecha_contable = ?
              AND p.estado = 'ABIERTA'
              AND c.id_agencia = ?
              AND c.activa = TRUE
              AND c.permite_efectivo = TRUE
              AND c.tipo_caja IN ('CONTROL', 'OPERATIVA')
              AND cc.id_agencia = c.id_agencia
              AND cc.cuenta_operable = TRUE
            FOR UPDATE OF p
            """;

        List<CajaEfectivoDisponible> datos = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapCaja(rs),
                idCaja,
                fechaContable,
                idAgencia
        );

        return datos.isEmpty() ? null : datos.get(0);
    }

    // =========================================================
    // DEPARTAMENTO OPERATIVO
    // =========================================================

    public Long obtenerDepartamentoOperativo(
            String codigoDepartamento
    ) {

        String sql = """
            SELECT id_departamento_operativo
            FROM cajas.departamentos_operativos
            WHERE codigo_departamento = ?
              AND estado = 'A'
            """;

        List<Long> datos = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getLong("id_departamento_operativo"),
                codigoDepartamento
        );

        return datos.isEmpty() ? null : datos.get(0);
    }

    // =========================================================
    // OPERACIÓN DE CAJA
    // =========================================================

    public Long obtenerOperacionCaja(
            String codigoOperacion
    ) {

        String sql = """
            SELECT id_operacion_caja
            FROM cajas.operaciones_caja
            WHERE codigo_operacion = ?
              AND estado = 'A'
            """;

        List<Long> datos = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getLong("id_operacion_caja"),
                codigoOperacion
        );

        return datos.isEmpty() ? null : datos.get(0);
    }

    public record Cuenta(Integer id, String codigo, String nombre) {}

    public Cuenta cuenta(Integer agencia, Integer id) {
        return jdbcTemplate.query("""
                SELECT id_catalogo_cuenta, codigo_cuenta, nombre_cuenta
                FROM contabilidad.catalogo_cuentas
                WHERE id_agencia = ? AND id_catalogo_cuenta = ?
                  AND cuenta_operable = TRUE
                """, (rs, i) -> new Cuenta(rs.getInt(1), rs.getString(2), rs.getString(3)),
                agencia, id).stream().findFirst().orElseThrow(() ->
                new IllegalArgumentException("Seleccione una cuenta operable de la agencia."));
    }
}
