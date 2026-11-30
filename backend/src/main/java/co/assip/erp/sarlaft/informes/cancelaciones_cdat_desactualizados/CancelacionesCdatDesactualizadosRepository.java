package co.assip.erp.sarlaft.informes.cancelaciones_cdat_desactualizados;

import co.assip.erp.sarlaft.informes.cancelaciones_cdat_desactualizados.dto.InformeCancelacionesCdatDesactualizadosDTO;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CancelacionesCdatDesactualizadosRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public CancelacionesCdatDesactualizadosRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<InformeCancelacionesCdatDesactualizadosDTO.Agencia> agencias(List<Integer> ids) {
        if (ids.isEmpty()) return List.of();
        return jdbc.query("""
            SELECT id_agencia, TRIM(codigo_agencia), nombre_agencia
            FROM general.datos_agencias
            WHERE id_agencia IN (:ids) AND TRIM(codigo_agencia) <> '00'
            ORDER BY codigo_agencia
            """, Map.of("ids", ids), (r, i) -> new InformeCancelacionesCdatDesactualizadosDTO.Agencia(
                r.getInt(1), r.getString(2), r.getString(3)));
    }

    public List<InformeCancelacionesCdatDesactualizadosDTO> consultar(LocalDate inicio, LocalDate fin, List<Integer> agencias) {
        if (agencias.isEmpty()) return List.of();
        String sql = """
            WITH cancelaciones AS MATERIALIZED (
                SELECT c.id_datos_personal, TRIM(g.codigo_agencia) AS codigo_agencia,
                       c.codigo_cdat, c.fecha_apertura_cdat, c.fecha_cancelacion_cdat, c.modalidad_cdat,
                       c.valor_apertura_cdat
                FROM cdat.cuentas_cdats c
                JOIN general.datos_agencias g ON g.id_agencia = c.id_agencia
                WHERE c.fecha_cancelacion_cdat BETWEEN :inicio AND :fin
                  AND c.estado_cdat = 'C'
                  AND c.id_agencia IN (:agencias)
            ), personas AS (
                SELECT DISTINCT id_datos_personal FROM cancelaciones
            ), fechas AS (
                SELECT d.id_datos_personal, d.fecha_actualizacion::date AS fecha_actualizacion
                FROM hoja_vida.datos_personales d JOIN personas p USING (id_datos_personal)
                WHERE d.fecha_actualizacion::date <= :fin
                UNION ALL
                SELECT h.id_datos_personal, h.fecha_actualizacion::date
                FROM hoja_vida.cierres_hoja_vida_personas h
                JOIN hoja_vida.cierres_hoja_vida c USING (id_cierre_hoja_vida)
                JOIN personas p ON p.id_datos_personal = h.id_datos_personal
                WHERE c.estado = 'D' AND h.fecha_actualizacion::date <= :fin
            ), ultima AS (
                SELECT id_datos_personal, MAX(fecha_actualizacion) AS fecha_actualizacion
                FROM fechas GROUP BY id_datos_personal
            )
            SELECT a.*, d.documento,
                   CASE WHEN d.tipo_persona = '2' THEN TRIM(d.nombres)
                        ELSE TRIM(CONCAT_WS(' ', d.primer_apellido, d.segundo_apellido, d.nombres))
                   END AS nombre_completo,
                   u.fecha_actualizacion,
                   CAST(:fin AS date) - u.fecha_actualizacion AS dias_desactualizado
            FROM cancelaciones a
            JOIN hoja_vida.datos_personales d USING (id_datos_personal)
            JOIN ultima u USING (id_datos_personal)
            WHERE CAST(:fin AS date) - u.fecha_actualizacion > 365
            ORDER BY a.codigo_agencia, a.fecha_cancelacion_cdat, a.codigo_cdat
            """;
        return jdbc.query(sql, Map.of("inicio", inicio, "fin", fin, "agencias", agencias),
            (r, i) -> new InformeCancelacionesCdatDesactualizadosDTO(
                r.getLong("id_datos_personal"), r.getString("codigo_agencia"),
                r.getString("documento"), r.getString("nombre_completo"),
                r.getString("codigo_cdat"), r.getObject("fecha_apertura_cdat", LocalDate.class),
                r.getObject("fecha_cancelacion_cdat", LocalDate.class),
                r.getString("modalidad_cdat"), r.getBigDecimal("valor_apertura_cdat"),
                r.getObject("fecha_actualizacion", LocalDate.class), r.getInt("dias_desactualizado")));
    }
}
