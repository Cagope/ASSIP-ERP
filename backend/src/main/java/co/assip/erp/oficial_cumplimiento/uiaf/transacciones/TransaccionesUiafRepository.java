package co.assip.erp.oficial_cumplimiento.uiaf.transacciones;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Fuente de movimientos de Depositos para el proceso UIAF Transacciones.
 *
 * Este repositorio devuelve movimientos sin aplicar topes ni asignar codigos
 * regulatorios. La conciliacion con Caja/Cartera/CDAT y la seleccion de
 * transacciones reportables pertenecen a la capa de servicio.
 */
@Repository
@RequiredArgsConstructor
public class TransaccionesUiafRepository {

    private final JdbcTemplate jdbc;

    public record MovimientoDeposito(
            long idExtracto,
            int idCuentaAhorro,
            int idAgencia,
            int idDatosPersonal,
            String numeroCuenta,
            String codigoProducto,
            LocalDate fecha,
            String codigoMovimiento,
            String modulo,
            String tipoComprobante,
            String numeroComprobante,
            BigDecimal debito,
            BigDecimal credito
    ) {
    }

    /**
     * Consulta los movimientos del periodo [inicio, finExclusivo).
     * El filtro por agencias se aplica antes de extraer datos personales.
     *
     * No se filtran movimientos por importe en SQL: una transaccion con
     * varios medios puede superar el umbral aunque sus partes no lo hagan.
     */
    public List<MovimientoDeposito> consultarMovimientosDepositos(
            LocalDate inicio,
            LocalDate finExclusivo,
            List<Integer> agenciasAutorizadas
    ) {
        if (inicio == null || finExclusivo == null || !inicio.isBefore(finExclusivo)) {
            throw new IllegalArgumentException("Periodo de consulta invalido");
        }
        if (agenciasAutorizadas == null || agenciasAutorizadas.isEmpty()) {
            return List.of();
        }
        List<Integer> agencias = agenciasAutorizadas.stream()
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (agencias.isEmpty()) {
            return List.of();
        }

        String placeholders = String.join(",", java.util.Collections.nCopies(agencias.size(), "?"));
        String sql = """
                SELECT e.id_extracto_cuenta_ahorro,
                       e.id_cuenta_ahorro,
                       c.id_agencia,
                       c.id_datos_personal,
                       TRIM(c.codigo_cuenta) AS numero_cuenta,
                       TRIM(f.codigo_forma) AS codigo_producto,
                       e.fecha_movimiento,
                       TRIM(e.tipo_movimiento) AS codigo_movimiento,
                       TRIM(e.modulo) AS modulo,
                       TRIM(e.tipo_comprobante) AS tipo_comprobante,
                       TRIM(e.numero_comprobante) AS numero_comprobante,
                       COALESCE(e.valor_debito, 0) AS debito,
                       COALESCE(e.valor_credito, 0) AS credito
                FROM depositos.extractos_cuentas_ahorros e
                JOIN depositos.cuentas_ahorro c
                  ON c.id_cuenta_ahorro = e.id_cuenta_ahorro
                JOIN depositos.formas_ahorro f
                  ON f.id_forma_ahorro = c.id_forma_ahorro
                WHERE e.fecha_movimiento >= ?
                  AND e.fecha_movimiento < ?
                  AND c.id_agencia IN (%s)
                  AND (COALESCE(e.valor_debito, 0) <> 0
                       OR COALESCE(e.valor_credito, 0) <> 0)
                ORDER BY e.fecha_movimiento, e.id_extracto_cuenta_ahorro
                """.formatted(placeholders);

        List<Object> params = new ArrayList<>();
        params.add(java.sql.Date.valueOf(inicio));
        params.add(java.sql.Date.valueOf(finExclusivo));
        params.addAll(agencias);

        return jdbc.query(sql, (rs, rowNum) -> mapearDeposito(rs), params.toArray());
    }

    private MovimientoDeposito mapearDeposito(ResultSet rs) throws SQLException {
        return new MovimientoDeposito(
                rs.getLong("id_extracto_cuenta_ahorro"),
                rs.getInt("id_cuenta_ahorro"),
                rs.getInt("id_agencia"),
                rs.getInt("id_datos_personal"),
                rs.getString("numero_cuenta"),
                rs.getString("codigo_producto"),
                rs.getObject("fecha_movimiento", LocalDate.class),
                rs.getString("codigo_movimiento"),
                rs.getString("modulo"),
                rs.getString("tipo_comprobante"),
                rs.getString("numero_comprobante"),
                rs.getBigDecimal("debito"),
                rs.getBigDecimal("credito")
        );
    }
}
