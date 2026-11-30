package co.assip.erp.seguridad.informes.actividades_modulo;

import co.assip.erp.seguridad.informes.actividades_modulo.dto.ActividadModuloDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ActividadModuloRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<ActividadModuloDTO> consultar(String modulo, LocalDate desde, LocalDate hasta) {
        String sql = """
            WITH actividades AS (
                SELECT 'LOG' AS fuente, l.id_log::bigint AS id_registro,
                       l.id_usuario, l.fecha_evento AS fecha_hora, l.modulo,
                       l.accion, COALESCE(l.descripcion, '') AS descripcion,
                       l.resultado, l.ip_origen AS ip_origen
                FROM seguridad.log_evento l
                WHERE UPPER(l.modulo) = :modulo AND l.fecha_evento >= :desde AND l.fecha_evento < :hasta
                  
                UNION ALL
                SELECT 'CIERRE_DIARIO', h.id_historial, h.fk_seguridad_creacion,
                       h.fecha_creacion, 'CONTABILIDAD',
                       CASE WHEN h.operacion = 'CIERRE' THEN 'CIERRE_DIARIO'
                            WHEN h.operacion = 'REAPERTURA' THEN 'REAPERTURA_DIARIA'
                            ELSE h.operacion END,
                       'Agencia ' || h.id_agencia || ' - fecha contable ' || TO_CHAR(h.fecha, 'DD/MM/YYYY')
                       || CASE WHEN NULLIF(TRIM(h.motivo), '') IS NOT NULL THEN ' - ' || h.motivo ELSE '' END, NULL::varchar AS resultado, NULL::varchar AS ip_origen
                FROM contabilidad.periodos_diarios_historial h
                WHERE h.fecha_creacion >= :desde AND h.fecha_creacion < :hasta
                  AND NOT EXISTS (
                      SELECT 1 FROM seguridad.log_evento l
                      WHERE l.id_usuario = h.fk_seguridad_creacion
                        AND l.modulo = 'CONTABILIDAD'
                        AND l.accion = CASE WHEN h.operacion = 'CIERRE' THEN 'CIERRE_DIARIO'
                                            WHEN h.operacion = 'REAPERTURA' THEN 'REAPERTURA_DIARIA'
                                            ELSE h.operacion END
                        AND ABS(EXTRACT(EPOCH FROM (l.fecha_evento - h.fecha_creacion))) < 2
                  )
                UNION ALL
                SELECT 'PERIODO_MENSUAL', h.id_historial, h.fk_seguridad_usuario,
                       h.fecha_accion, 'CONTABILIDAD', h.accion || '_MENSUAL',
                       'Período contable ' || h.id_periodo_contable
                       || ' - ' || COALESCE(h.estado_anterior, 'SIN ESTADO')
                       || ' → ' || COALESCE(h.estado_nuevo, 'SIN ESTADO')
                       || CASE WHEN NULLIF(TRIM(h.justificacion), '') IS NOT NULL
                               THEN ' - ' || h.justificacion ELSE '' END, NULL::varchar AS resultado, NULL::varchar AS ip_origen
                FROM contabilidad.periodos_contables_historial h
                WHERE h.fecha_accion >= :desde AND h.fecha_accion < :hasta
            )
            SELECT a.fuente, a.id_registro, a.id_usuario,
                   CASE
                       WHEN u.id_usuario IS NULL THEN 'USUARIO HISTÓRICO #' || a.id_usuario
                       WHEN NULLIF(TRIM(u.nombre_completo), '') IS NOT NULL
                           THEN u.username || ' - ' || TRIM(u.nombre_completo)
                       ELSE u.username
                   END AS usuario,
                   a.fecha_hora, a.modulo, a.accion, a.descripcion, a.resultado, a.ip_origen
            FROM actividades a
            LEFT JOIN seguridad.usuarios u ON u.id_usuario = a.id_usuario
            WHERE a.modulo = :modulo
            ORDER BY a.fecha_hora DESC, a.fuente, a.id_registro DESC
            """;
        var params = new MapSqlParameterSource()
                .addValue("modulo", modulo)
                .addValue("desde", Timestamp.valueOf(desde.atStartOfDay()))
                .addValue("hasta", Timestamp.valueOf(hasta.plusDays(1).atStartOfDay()));
        return jdbc.query(sql, params, (rs, i) -> new ActividadModuloDTO(
                rs.getString("fuente"), rs.getLong("id_registro"), rs.getInt("id_usuario"),
                rs.getString("usuario"), rs.getTimestamp("fecha_hora").toLocalDateTime(),
                rs.getString("modulo"), rs.getString("accion"), rs.getString("descripcion"),
                rs.getString("resultado"), rs.getString("ip_origen")));
    }

    public List<String> modulos() {
        return jdbc.getJdbcTemplate().queryForList("""
            SELECT DISTINCT modulo
            FROM (
                SELECT UPPER(TRIM(modulo)) AS modulo
                FROM seguridad.log_evento
                WHERE modulo IS NOT NULL AND TRIM(modulo) <> ''
                UNION
                SELECT 'CONTABILIDAD' AS modulo
                FROM contabilidad.periodos_diarios_historial
                UNION
                SELECT 'CONTABILIDAD' AS modulo
                FROM contabilidad.periodos_contables_historial
            ) fuentes
            ORDER BY modulo
            """, String.class);
    }
}
