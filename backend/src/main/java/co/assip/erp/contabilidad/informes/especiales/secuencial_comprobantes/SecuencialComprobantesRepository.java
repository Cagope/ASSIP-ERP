package co.assip.erp.contabilidad.informes.especiales.secuencial_comprobantes;

import co.assip.erp.contabilidad.informes.especiales.secuencial_comprobantes.dto.SecuencialComprobantesFilaDTO;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;

/**
 * Consultas del informe Secuencial de Comprobantes.
 *
 * Incluye movimientos en estados A (activo) y C (contabilizado).
 * Excluye movimientos anulados en estado N.
 *
 * Agrupa por tipo, número de comprobante y fecha.
 */
@Repository
public class SecuencialComprobantesRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SecuencialComprobantesRepository(
            NamedParameterJdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Consulta los comprobantes de una agencia y período.
     *
     * Consolida los débitos y créditos de cada comprobante,
     * respetando el tipo, número y fecha del movimiento.
     *
     * Ordena por tipo de comprobante, consecutivo y fecha.
     */
    public List<SecuencialComprobantesFilaDTO> consultar(
            List<Integer> agencias,
            LocalDate fechaInicial,
            LocalDate fechaFinal
    ) {

        String sql = """
                SELECT
                    TRIM(ag.codigo_agencia) AS codigo_agencia,
                    TRIM(ac.tipo_comprobante) AS tipo_comprobante,
                    COALESCE(
                        MAX(tc.nombre_tipo_comprobante),
                        TRIM(ac.tipo_comprobante)
                    ) AS nombre_tipo_comprobante,
                    TRIM(ac.numero_comprobante) AS numero_comprobante,
                    ac.fecha_auxiliar AS fecha,
                    SUM(COALESCE(ac.valor_debito, 0)) AS total_debitos,
                    SUM(COALESCE(ac.valor_credito, 0)) AS total_creditos
                FROM contabilidad.auxiliares_contables ac
                INNER JOIN general.datos_agencias ag ON ag.id_agencia = ac.id_agencia
                LEFT JOIN contabilidad.tipos_comprobantes tc
                    ON tc.id_agencia = ac.id_agencia
                    AND tc.tipo_comprobante = ac.tipo_comprobante
                WHERE ac.id_agencia IN (:agencias)
                    AND ac.fecha_auxiliar >= :fechaInicial
                    AND ac.fecha_auxiliar <= :fechaFinal
                    AND TRIM(ac.estado_movimiento) IN ('A', 'C')
                GROUP BY
                    ac.id_agencia,
                    ag.codigo_agencia,
                    ac.tipo_comprobante,
                    ac.numero_comprobante,
                    ac.fecha_auxiliar
                ORDER BY
                    TRIM(ag.codigo_agencia),
                    TRIM(ac.tipo_comprobante),
                    TRIM(ac.numero_comprobante),
                    ac.fecha_auxiliar
                """;

        return jdbcTemplate.query(
                sql,
                new MapSqlParameterSource()
                        .addValue("agencias", agencias)
                        .addValue("fechaInicial", Date.valueOf(fechaInicial))
                        .addValue("fechaFinal", Date.valueOf(fechaFinal)),
                (rs, rowNum) -> new SecuencialComprobantesFilaDTO(
                        rs.getString("codigo_agencia"),
                        rs.getString("tipo_comprobante"),
                        rs.getString("nombre_tipo_comprobante"),
                        rs.getString("numero_comprobante"),
                        rs.getObject("fecha", LocalDate.class),
                        rs.getBigDecimal("total_debitos"),
                        rs.getBigDecimal("total_creditos")
                )
        );
    }
}