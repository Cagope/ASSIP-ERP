package co.assip.erp.sarlaft.informes.fechas_actualizacion_asociados;

import co.assip.erp.sarlaft.informes.fechas_actualizacion_asociados.dto.InformeFechasActualizacionAsociadosDTO.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class FechasActualizacionAsociadosRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Agencia> agencias(List<Integer> ids) {
        if (ids.isEmpty()) return List.of();
        return jdbc.query("""
            SELECT id_agencia, TRIM(codigo_agencia), nombre_agencia
            FROM general.datos_agencias
            WHERE id_agencia IN (:ids) AND TRIM(codigo_agencia) <> '00'
            ORDER BY codigo_agencia
            """, Map.of("ids", ids), (r, n) -> new Agencia(r.getInt(1), r.getString(2), r.getString(3)));
    }

    public List<LocalDate> periodos(List<Integer> ids) {
        if (ids.isEmpty()) return List.of();
        return jdbc.query("""
            SELECT DISTINCT fecha_cierre FROM depositos.cierres_mensuales
            WHERE estado_cierre = 'C' AND fecha_cierre <= :hoy
            ORDER BY fecha_cierre DESC
            """, Map.of("hoy", LocalDate.now(java.time.ZoneId.of("America/Bogota"))),
            (r, n) -> r.getObject(1, LocalDate.class));
    }

    public List<Detalle> consultar(List<Integer> ids, LocalDate corte) {
        return jdbc.query("""
            WITH poblacion AS (
                SELECT DISTINCT ca.id_datos_personal, TRIM(a.codigo_agencia) AS agencia
                FROM depositos.cierres_mensuales_detalle d
                JOIN depositos.cierres_mensuales c ON c.id_cierre_mensual = d.id_cierre_mensual
                JOIN depositos.cuentas_ahorro ca ON ca.id_cuenta_ahorro = d.id_cuenta_ahorro
                JOIN general.datos_agencias a ON a.id_agencia = d.id_agencia
                WHERE c.estado_cierre = 'C' AND c.fecha_cierre = :corte
                  AND d.id_agencia IN (:ids) AND TRIM(d.codigo_forma) = '01'
                  AND ca.fecha_apertura_cuenta <= :corte
            ), personas AS (
                SELECT id_datos_personal, STRING_AGG(DISTINCT agencia, ', ' ORDER BY agencia) AS agencia
                FROM poblacion GROUP BY id_datos_personal
            )
            SELECT p.agencia, h.documento, h.nombre, h.fecha_actualizacion
            FROM personas p
            JOIN LATERAL (
                SELECT TRIM(documento) AS documento,
                       CASE WHEN tipo_persona = '2' THEN TRIM(nombres)
                            ELSE TRIM(CONCAT_WS(' ', primer_apellido, segundo_apellido, nombres)) END AS nombre,
                       fecha_actualizacion
                FROM reporting.vw_hoja_vida_general_total_reciente
                WHERE id_datos_personal = p.id_datos_personal
                ORDER BY fecha_actualizacion DESC NULLS LAST, documento, nombre
                LIMIT 1
            ) h ON TRUE
            ORDER BY h.nombre, h.documento
            """, Map.of("ids", ids, "corte", corte), (r, n) -> new Detalle(
                r.getString(1), r.getString(2), r.getString(3), r.getObject(4, LocalDate.class)));
    }
}
