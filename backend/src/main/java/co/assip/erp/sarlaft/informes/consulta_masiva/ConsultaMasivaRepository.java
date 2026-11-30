package co.assip.erp.sarlaft.informes.consulta_masiva;

import co.assip.erp.sarlaft.informes.consulta_masiva.dto.InformeConsultaMasivaDTO.*;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ConsultaMasivaRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Agencia> agencias(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        return jdbc.query("""
            SELECT id_agencia, TRIM(codigo_agencia), nombre_agencia
            FROM general.datos_agencias
            WHERE id_agencia IN (:ids) AND TRIM(codigo_agencia) <> '00'
            ORDER BY codigo_agencia
            """, Map.of("ids", ids), (r, n) -> new Agencia(r.getInt(1), r.getString(2), r.getString(3)));
    }

    public List<Detalle> consultar(List<Integer> ids, Solicitud q) {
        return jdbc.query("""
            WITH poblacion AS (
                SELECT c.id_datos_personal
                FROM depositos.cuentas_ahorro c
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = c.id_forma_ahorro
                WHERE c.id_agencia IN (:ids) AND c.saldo_actual_cuenta <> 0
                  AND EXISTS (
                      SELECT 1 FROM depositos.extractos_cuentas_ahorros e
                      WHERE e.id_cuenta_ahorro = c.id_cuenta_ahorro
                        AND (CAST(:fecha AS date) - e.fecha_movimiento::date) <= :dias
                        AND e.tipo_movimiento <> CASE WHEN f.codigo_forma = '01'
                            THEN '008' ELSE '005' END
                  )
                UNION
                SELECT id_datos_personal FROM cdat.cuentas_cdats
                WHERE id_agencia IN (:ids) AND saldo_actual_cdat <> 0
                UNION
                SELECT id_datos_personal FROM cartera.carteras_creditos
                WHERE id_agencia IN (:ids) AND saldo_actual <> 0
                  AND EXTRACT(YEAR FROM fecha_contable) <> :anio
            ), personas AS (
                SELECT DISTINCT ON (TRIM(h.documento))
                    'C' AS tipo, TRIM(h.documento) AS documento,
                    TRIM(CONCAT_WS(' ', NULLIF(TRIM(h.primer_apellido), ''),
                        NULLIF(TRIM(h.segundo_apellido), ''), NULLIF(TRIM(h.nombres), ''))) AS nombre
                FROM poblacion p
                JOIN reporting.vw_hoja_vida_general_total_reciente h
                    ON h.id_datos_personal = p.id_datos_personal
                WHERE TRIM(h.tipo_documento) = 'C'
                  AND NULLIF(TRIM(h.documento), '') IS NOT NULL
                ORDER BY TRIM(h.documento), h.fecha_actualizacion DESC NULLS LAST, h.id_datos_personal, nombre
            )
            SELECT tipo, documento, nombre FROM personas ORDER BY documento
            """, Map.of("ids", ids, "fecha", q.fechaReferencia(), "dias", q.diasAntiguedad(),
                "anio", q.fechaReferencia().getYear()),
                (r, n) -> new Detalle(r.getString(1), r.getString(2), r.getString(3)));
    }
}
