package co.assip.erp.oficial_cumplimiento.uiaf.productos;

import co.assip.erp.oficial_cumplimiento.uiaf.productos.dto.ProductoUiafDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Consultas de solo lectura. Los movimientos se toman de fotografías mensuales. */
@Repository
@RequiredArgsConstructor
public class ProductosUiafRepository {
    private final JdbcTemplate jdbc;

    public List<ProductoUiafDTO> consultar(LocalDate inicio, LocalDate corte) {
        List<ProductoUiafDTO> resultado = new ArrayList<>();
        for (int agencia : new int[] {2, 3}) {
            consultarDepositos(resultado, agencia, inicio, corte);
            consultarCdat(resultado, agencia, inicio, corte);
            consultarCartera(resultado, agencia, inicio, corte);
        }
        return resultado;
    }

    private void consultarDepositos(List<ProductoUiafDTO> destino, int agencia, LocalDate inicio, LocalDate corte) {
        String sql = """
            WITH cierre_actual AS (
                SELECT MAX(id_cierre_mensual) AS id
                FROM depositos.cierres_mensuales
                WHERE fecha_cierre = ?
            ), cierre_anterior AS (
                SELECT MAX(id_cierre_mensual) AS id
                FROM depositos.cierres_mensuales
                WHERE fecha_cierre = (?::date - INTERVAL '1 day')::date
            ), actual AS (
                SELECT d.* FROM depositos.cierres_mensuales_detalle d
                JOIN cierre_actual c ON c.id = d.id_cierre_mensual
                WHERE d.id_agencia = ?
            ), anterior AS (
                SELECT d.* FROM depositos.cierres_mensuales_detalle d
                JOIN cierre_anterior c ON c.id = d.id_cierre_mensual
                WHERE d.id_agencia = ?
            )
            SELECT (SELECT LPAD(TRIM(da.codigo_agencia), 2, '0') FROM general.datos_agencias da WHERE da.id_agencia = ?)
                   || LPAD(COALESCE(a.codigo_forma, p.codigo_forma)::text, 2, '0')
                   || COALESCE(a.codigo_cuenta, p.codigo_cuenta)::text AS producto,
                   COALESCE(a.codigo_forma, p.codigo_forma) AS forma,
                   COALESCE(a.fecha_apertura_cuenta, p.fecha_apertura_cuenta) AS apertura,
                   COALESCE(a.estado_cuenta, p.estado_cuenta) AS estado,
                   COALESCE(a.documento, p.documento) AS documento,
                   COALESCE(a.nombre_completo, p.nombre_completo) AS nombre,
                   maestro.id_datos_personal AS id_datos_personal,
                   COALESCE(a.saldo_cierre, 0) AS saldo,
                   COALESCE(a.saldo_cierre, 0) AS valor_real,
                   COALESCE(a.total_creditos, 0) - COALESCE(p.total_creditos, 0) AS entradas,
                   COALESCE(a.total_debitos, 0) - COALESCE(p.total_debitos, 0) AS salidas
            FROM actual a FULL JOIN anterior p ON p.id_cuenta_ahorro = a.id_cuenta_ahorro
            LEFT JOIN depositos.cuentas_ahorro maestro ON maestro.id_cuenta_ahorro = COALESCE(a.id_cuenta_ahorro, p.id_cuenta_ahorro)
            ORDER BY producto
            """;
        jdbc.query(sql, (RowCallbackHandler) rs -> {
            String forma = rs.getString("forma");
            String tipo = "01".equals(forma) ? "70" : "07".equals(forma) ? "67" : "01";
            destino.add(producto(destino.size()+1L, rs.getString("producto"), tipo,
                    fecha(rs, "apertura"), rs.getString("estado"),
                    importe(rs,"entradas"), importe(rs,"salidas"), importe(rs,"saldo"),
                    rs.getString("documento"),rs.getString("nombre"),"DEPOSITOS", agencia, rs.getObject("id_datos_personal", Integer.class), importe(rs,"valor_real")));
        }, corte, inicio, agencia, agencia, agencia);
    }

    private void consultarCdat(List<ProductoUiafDTO> destino, int agencia, LocalDate inicio, LocalDate corte) {
        String sql = """
            WITH actual AS (
                SELECT d.* FROM cdat.cierres_mensuales_cdats_detalle d
                JOIN cdat.cierres_mensuales_cdats c
                  ON c.id_cierre_mensual_cdat = d.id_cierre_mensual_cdat
                WHERE c.fecha_corte = ? AND c.id_agencia = ?
            ), anterior AS (
                SELECT d.* FROM cdat.cierres_mensuales_cdats_detalle d
                JOIN cdat.cierres_mensuales_cdats c
                  ON c.id_cierre_mensual_cdat = d.id_cierre_mensual_cdat
                WHERE c.fecha_corte = (?::date - INTERVAL '1 day')::date AND c.id_agencia = ?
            )
            SELECT (SELECT LPAD(TRIM(da.codigo_agencia), 2, '0') FROM general.datos_agencias da WHERE da.id_agencia = ?)
                   || COALESCE(a.codigo_cdat,p.codigo_cdat)::text AS producto,
                   COALESCE(a.fecha_apertura_cdat,p.fecha_apertura_cdat) AS apertura,
                   COALESCE(a.estado_cdat,p.estado_cdat) AS estado,
                   COALESCE(a.documento,p.documento) AS documento,
                   COALESCE(a.nombre_completo,p.nombre_completo) AS nombre,
                   maestro.id_datos_personal AS id_datos_personal,
                   CASE WHEN a.estado_cdat = 'A' THEN a.saldo_actual_cdat ELSE 0 END AS saldo,
                   COALESCE(a.saldo_actual_cdat, 0) AS valor_real,
                   CASE WHEN p.id_cuenta_cdat IS NULL THEN COALESCE(a.valor_apertura_cdat,0) ELSE 0 END AS entradas,
                   CASE WHEN p.estado_cdat = 'A' AND a.estado_cdat = 'C'
                        THEN COALESCE(p.saldo_actual_cdat,0) ELSE 0 END AS salidas
            FROM actual a
            FULL JOIN anterior p ON p.id_cuenta_cdat = a.id_cuenta_cdat
            LEFT JOIN cdat.cuentas_cdats maestro
              ON maestro.id_cuenta_cdat = COALESCE(a.id_cuenta_cdat, p.id_cuenta_cdat)
            WHERE
                -- Titulos vigentes al corte.
                a.estado_cdat = 'A'
                -- Titulos cancelados durante el mes: la fecha de estado
                -- identifica el periodo, incluso si no existian en mayo.
                OR (
                    COALESCE(a.estado_cdat, p.estado_cdat) = 'C'
                    AND maestro.fecha_estado_cdat >= ?
                    AND maestro.fecha_estado_cdat <= ?
                )
                -- Titulos que figuraban activos en mayo pero desaparecen
                -- del cierre de junio tras su cancelacion.
                OR (
                    a.id_cuenta_cdat IS NULL
                    AND p.estado_cdat = 'A'
                    AND maestro.estado_cdat = 'C'
                    AND maestro.fecha_estado_cdat >= ?
                    AND maestro.fecha_estado_cdat <= ?
                )
            ORDER BY producto
            """;
        jdbc.query(sql, (RowCallbackHandler) rs -> destino.add(producto(destino.size()+1L,
                rs.getString("producto"),"05",fecha(rs,"apertura"),rs.getString("estado"),
                importe(rs,"entradas"),importe(rs,"salidas"),importe(rs,"saldo"),
                rs.getString("documento"),rs.getString("nombre"),"CDAT", agencia, rs.getObject("id_datos_personal", Integer.class), importe(rs,"valor_real"))),
                corte,agencia,inicio,agencia,agencia,inicio,corte,inicio,corte);
    }

    /**
     * PMSO Cartera: productos activos al corte y cancelados durante el mes.
     * Se excluyen las cancelaciones historicas. Los abonos de capital proceden
     * de extractos vigentes, no de diferencias entre saldos.
     */
    private void consultarCartera(List<ProductoUiafDTO> destino, int agencia, LocalDate inicio, LocalDate corte) {
        String sql = """
            WITH actual AS (
                SELECT f.*
                FROM cartera.cierres_cartera_creditos f
                JOIN cartera.cierres_cartera c
                  ON c.id_cierre_cartera = f.id_cierre_cartera
                WHERE c.fecha_corte = ? AND f.id_agencia = ?
            ), anterior AS (
                SELECT f.*
                FROM cartera.cierres_cartera_creditos f
                JOIN cartera.cierres_cartera c
                  ON c.id_cierre_cartera = f.id_cierre_cartera
                WHERE c.fecha_corte = (?::date - INTERVAL '1 day')::date
                  AND f.id_agencia = ?
            ), movimientos AS (
                SELECT e.id_cartera_credito,
                       SUM(COALESCE(e.valor_capital, 0)) AS abonos_capital,
                       COUNT(*) AS cantidad_movimientos
                FROM cartera.extractos_cartera e
                WHERE e.fecha_contable BETWEEN ? AND ?
                  AND e.estado = 'A'
                GROUP BY e.id_cartera_credito
            )
            SELECT (SELECT LPAD(TRIM(da.codigo_agencia), 2, '0') FROM general.datos_agencias da WHERE da.id_agencia = ?)
                   || LPAD(a.codigo_linea_credito::text, 2, '0')
                   || a.pagare_cartera::text AS producto,
                   a.codigo_clasificacion_credito AS clasificacion,
                   a.fecha_desembolso AS apertura,
                   a.codigo_estado_cartera AS estado,
                   a.documento AS documento,
                   TRIM(CONCAT_WS(' ', a.nombres, a.primer_apellido,
                        a.segundo_apellido)) AS nombre,
                   maestro.id_datos_personal AS id_datos_personal,
                   COALESCE(a.saldo_actual, 0) AS saldo,
                   COALESCE(a.saldo_actual, 0) AS valor_real,
                   CASE
                       WHEN p.id_cartera_credito IS NULL
                            AND a.fecha_desembolso BETWEEN ? AND ?
                       THEN COALESCE(a.valor_desembolsado, 0)
                       ELSE 0
                   END AS entradas,
                   COALESCE(m.abonos_capital, 0) AS salidas
            FROM actual a
            LEFT JOIN cartera.carteras_creditos maestro ON maestro.id_cartera_credito = a.id_cartera_credito
            LEFT JOIN anterior p ON p.id_cartera_credito = a.id_cartera_credito
            LEFT JOIN movimientos m ON m.id_cartera_credito = a.id_cartera_credito
            WHERE a.codigo_estado_cartera = 'A'
               OR (
                   a.codigo_estado_cartera = 'C'
                   AND (
                       p.codigo_estado_cartera = 'A'
                       OR (p.id_cartera_credito IS NULL
                           AND COALESCE(m.cantidad_movimientos, 0) > 0)
                   )
               )
            ORDER BY producto
            """;
        jdbc.query(sql, (RowCallbackHandler) rs -> {
            String clasificacion = rs.getString("clasificacion");
            String tipo = "C".equals(clasificacion) ? "09"
                    : ("M".equals(clasificacion) || "P".equals(clasificacion) ? "11" : "08");
            destino.add(producto(destino.size() + 1L, rs.getString("producto"), tipo,
                    fecha(rs, "apertura"), rs.getString("estado"),
                    importe(rs, "entradas"), importe(rs, "salidas"), importe(rs, "saldo"),
                    rs.getString("documento"), rs.getString("nombre"), "CARTERA", agencia, rs.getObject("id_datos_personal", Integer.class), importe(rs,"valor_real")));
        }, corte, agencia, inicio, agencia, inicio, corte, agencia, inicio, corte);
    }

    private ProductoUiafDTO producto(long csc,String codigo,String tipo,LocalDate apertura,
            String estado,BigDecimal entradas,BigDecimal salidas,BigDecimal saldo,
            String documento,String nombre,String modulo,int agencia,Integer idDatosPersonal,BigDecimal valorReal) {
        String estadoUiaf = "CARTERA".equals(modulo) ? "1" : (saldo.signum() == 0 ? "2" : "1");
        String municipio = agencia == 2 ? "68679" : "68001";
        return new ProductoUiafDTO(csc,codigo,tipo,apertura,municipio,estadoUiaf,
                entradas,salidas,saldo,documento,nombre,modulo, valorReal,
                codigoAgencia(agencia), estado, idDatosPersonal);
    }


    /** Codigo institucional de agencia, nunca el identificador interno. */
    private String codigoAgencia(int idAgencia) {
        String codigo = jdbc.queryForObject(
                "SELECT codigo_agencia FROM general.datos_agencias WHERE id_agencia = ?",
                String.class, idAgencia);
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalStateException("Agencia sin codigo de negocio: " + idAgencia);
        }
        return String.format(java.util.Locale.ROOT, "%2s", codigo.trim()).replace(' ', '0');
    }

    private BigDecimal importe(ResultSet rs,String columna) throws SQLException {
        BigDecimal valor=rs.getBigDecimal(columna);
        return valor==null?BigDecimal.ZERO:valor;
    }

    private LocalDate fecha(ResultSet rs,String columna) throws SQLException {
        java.sql.Date valor=rs.getDate(columna);
        return valor==null?null:valor.toLocalDate();
    }
}
