package co.assip.erp.sarlaft.informes.pagos_cartera_desactualizados;

import co.assip.erp.sarlaft.informes.pagos_cartera_desactualizados.dto.InformePagosCarteraDesactualizadosDTO;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PagosCarteraDesactualizadosRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public PagosCarteraDesactualizadosRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<InformePagosCarteraDesactualizadosDTO> consultar(LocalDate inicio, LocalDate fin, List<Integer> agencias) {
        if (agencias.isEmpty()) return List.of();
        String sql = """
            WITH pagos AS MATERIALIZED (
                SELECT e.id_extracto_cartera, c.id_datos_personal,
                       c.codigo_agencia, c.nombre_linea_credito, c.pagare_cartera,
                       e.fecha_pago, e.tipo_comprobante, e.numero_comprobante,
                       CONCAT_WS(' + ',
                           CASE WHEN e.pago_efectivo > 0 THEN 'EFECTIVO' END,
                           CASE WHEN e.pago_cheques > 0 THEN 'CHEQUE' END,
                           CASE WHEN e.pago_notas > 0 THEN 'NOTA' END,
                           CASE WHEN e.pago_consignacion > 0 THEN 'CONSIGNACIÓN' END,
                           CASE WHEN e.pago_pse > 0 THEN 'PSE' END,
                           CASE WHEN e.otro_pago > 0 THEN 'OTROS' END
                       ) AS forma_pago,
                       COALESCE(e.pago_efectivo, 0) + COALESCE(e.pago_cheques, 0)
                       + COALESCE(e.pago_notas, 0) + COALESCE(e.pago_consignacion, 0)
                       + COALESCE(e.pago_pse, 0) + COALESCE(e.otro_pago, 0) AS valor_pago
                FROM cartera.extractos_cartera e
                JOIN cartera.vw_cartera_creditos_total c
                  ON c.id_cartera_credito = e.id_cartera_credito
                WHERE e.estado = 'A' AND e.fecha_pago BETWEEN :inicio AND :fin
                  AND c.id_agencia IN (:agencias)
            ), personas AS (
                SELECT DISTINCT id_datos_personal FROM pagos WHERE valor_pago > 0
            ), fechas AS (
                SELECT d.id_datos_personal, d.fecha_actualizacion
                FROM hoja_vida.datos_personales d JOIN personas p USING (id_datos_personal)
                WHERE d.fecha_actualizacion <= :fin
                UNION ALL
                SELECT h.id_datos_personal, h.fecha_actualizacion
                FROM hoja_vida.cierres_hoja_vida_personas h
                JOIN hoja_vida.cierres_hoja_vida c USING (id_cierre_hoja_vida)
                JOIN personas p ON p.id_datos_personal = h.id_datos_personal
                WHERE c.estado = 'D' AND h.fecha_actualizacion <= :fin
            ), ultima AS (
                SELECT id_datos_personal, MAX(fecha_actualizacion) AS fecha_actualizacion
                FROM fechas GROUP BY id_datos_personal
            )
            SELECT p.*, d.documento,
                   TRIM(CONCAT_WS(' ', d.primer_apellido, d.segundo_apellido, d.nombres)) AS nombre_completo,
                   u.fecha_actualizacion,
                   CAST(:fin AS date) - u.fecha_actualizacion AS dias_desactualizado
            FROM pagos p
            JOIN hoja_vida.datos_personales d USING (id_datos_personal)
            JOIN ultima u USING (id_datos_personal)
            WHERE p.valor_pago > 0 AND CAST(:fin AS date) - u.fecha_actualizacion > 365
            ORDER BY p.fecha_pago, p.codigo_agencia, p.id_extracto_cartera
            """;
        return jdbc.query(sql, Map.of("inicio", inicio, "fin", fin, "agencias", agencias),
            (r, i) -> new InformePagosCarteraDesactualizadosDTO(
                r.getLong("id_extracto_cartera"), r.getString("codigo_agencia"),
                r.getString("documento"), r.getString("nombre_completo"),
                r.getString("nombre_linea_credito"), r.getString("pagare_cartera"),
                r.getObject("fecha_pago", LocalDate.class), r.getString("tipo_comprobante"),
                r.getString("numero_comprobante"), r.getString("forma_pago"),
                r.getBigDecimal("valor_pago"), r.getObject("fecha_actualizacion", LocalDate.class),
                r.getInt("dias_desactualizado")));
    }
}
