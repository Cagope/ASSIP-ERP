
package co.assip.erp.cajas.informes.movimientos_recaudos_convenios;

import co.assip.erp.cajas.informes.movimientos_recaudos_convenios.dto.MovimientosRecaudosConveniosItemDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MovimientosRecaudosConveniosRepository {

    private final JdbcTemplate jdbc;

    public List<Map<String, Object>> agencias() {
        return jdbc.queryForList("""
            SELECT
                id_agencia AS "idAgencia",
                codigo_agencia AS "codigoAgencia",
                nombre_agencia AS "nombreAgencia"
            FROM general.datos_agencias
            ORDER BY codigo_agencia
            """);
    }

    public List<Map<String, Object>> convenios(Integer agencia) {
        return jdbc.queryForList("""
            SELECT
                id_convenio AS "idConvenio",
                codigo_convenio AS "codigoConvenio",
                nombre_convenio AS "nombreConvenio"
            FROM cajas.convenios_recaudo
            WHERE id_agencia = ?
            ORDER BY codigo_convenio
            """, agencia);
    }

    public boolean convenioPertenece(Integer agencia, Long convenio) {

        Integer total = jdbc.queryForObject("""
            SELECT COUNT(*)
            FROM cajas.convenios_recaudo
            WHERE id_agencia = ?
              AND id_convenio = ?
            """, Integer.class, agencia, convenio);

        return total != null && total > 0;
    }

    public List<MovimientosRecaudosConveniosItemDTO> listar(
            Integer agencia,
            LocalDate desde,
            LocalDate hasta,
            Long convenio
    ) {

        return jdbc.query("""
            SELECT
                r.id_recaudo_convenio,
                r.fecha_recaudo,
                c.codigo_convenio,
                c.nombre_convenio,
                TRIM(a.codigo_cuenta) AS codigo_cuenta,
                COALESCE(
                    r.numero_factura,
                    r.documento_soporte
                ) AS numero_factura,
                r.tipo_comprobante,
                r.numero_comprobante,
                r.estado_recaudo,
                r.valor_recaudo
            FROM cajas.recaudos_convenios r
            JOIN cajas.convenios_recaudo c
                ON c.id_convenio = r.id_convenio
            LEFT JOIN depositos.cuentas_ahorro a
                ON a.id_cuenta_ahorro = c.id_cuenta_ahorro
            WHERE c.id_agencia = ?
              AND r.fecha_recaudo BETWEEN ? AND ?
              AND (
                  CAST(? AS BIGINT) IS NULL
                  OR r.id_convenio = CAST(? AS BIGINT)
              )
            ORDER BY
                r.fecha_recaudo,
                r.id_recaudo_convenio
            """,
                (rs, row) -> MovimientosRecaudosConveniosItemDTO.builder()
                        .idRecaudoConvenio(
                                rs.getLong("id_recaudo_convenio")
                        )
                        .fechaRecaudo(
                                rs.getDate("fecha_recaudo").toLocalDate()
                        )
                        .codigoConvenio(
                                rs.getString("codigo_convenio")
                        )
                        .nombreConvenio(
                                rs.getString("nombre_convenio")
                        )
                        .codigoCuenta(
                                rs.getString("codigo_cuenta")
                        )
                        .numeroFactura(
                                rs.getString("numero_factura")
                        )
                        .tipoComprobante(
                                rs.getString("tipo_comprobante")
                        )
                        .numeroComprobante(
                                rs.getString("numero_comprobante")
                        )
                        .estadoRecaudo(
                                rs.getString("estado_recaudo")
                        )
                        .valorRecaudo(
                                rs.getBigDecimal("valor_recaudo")
                        )
                        .build(),
                agencia,
                desde,
                hasta,
                convenio,
                convenio
        );
    }
}
