package co.assip.erp.tesoreria.informes.operaciones_pendientes;

import co.assip.erp.tesoreria.informes.operaciones_pendientes.dto.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Repository
public class OperacionesPendientesInformeRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public OperacionesPendientesInformeRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> agencias(List<Integer> agencias) {
        return jdbc.queryForList("""
            SELECT id_agencia AS "idAgencia", codigo_agencia AS "codigoAgencia",
                   nombre_agencia AS "nombreAgencia"
            FROM general.datos_agencias
            WHERE id_agencia IN (:agencias)
            ORDER BY codigo_agencia
            """, Map.of("agencias", agencias));
    }

    // Consulta exclusivamente operaciones vigentes con saldo positivo.
    public List<OperacionesPendientesDetalleDTO> consultar(List<Integer> agencias) {
        return jdbc.query("""
            SELECT da.codigo_agencia, da.nombre_agencia, op.modulo_origen,
                   op.proceso_origen, op.naturaleza, op.fecha_documento,
                   CURRENT_DATE - op.fecha_documento AS dias,
                   CASE
                       WHEN op.fecha_documento > CURRENT_DATE THEN 'FECHA FUTURA'
                       WHEN op.fecha_documento = CURRENT_DATE THEN 'DEL DIA'
                       WHEN CURRENT_DATE - op.fecha_documento <= 3 THEN '1 A 3 DIAS'
                       WHEN CURRENT_DATE - op.fecha_documento <= 7 THEN '4 A 7 DIAS'
                       WHEN CURRENT_DATE - op.fecha_documento <= 15 THEN '8 A 15 DIAS'
                       WHEN CURRENT_DATE - op.fecha_documento <= 30 THEN '16 A 30 DIAS'
                       ELSE 'MAS DE 30 DIAS'
                   END AS rango,
                   dp.documento,
                   NULLIF(TRIM(CONCAT_WS(' ', dp.nombres, dp.primer_apellido,
                       dp.segundo_apellido)), '') AS nombre_tercero,
                   op.concepto, op.valor_original, op.valor_ejecutado,
                   op.valor_original - op.valor_ejecutado AS saldo,
                   ROUND(op.valor_ejecutado * 100.0 / NULLIF(op.valor_original, 0), 2) AS porcentaje,
                   op.estado, u.username, u.nombre_completo,
                   op.fecha_creacion, op.fecha_edicion
            FROM tesoreria.operaciones_pendientes op
            JOIN general.datos_agencias da ON da.id_agencia = op.id_agencia
            LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal = op.id_datos_personal
            LEFT JOIN seguridad.usuarios u ON u.id_usuario = op.fk_seguridad_creacion
            WHERE op.id_agencia IN (:agencias)
              AND op.estado IN ('PENDIENTE', 'PARCIAL')
              AND op.valor_original > op.valor_ejecutado
            ORDER BY op.fecha_documento, da.codigo_agencia, op.modulo_origen,
                     op.proceso_origen, op.id_operacion_pendiente
            """, Map.of("agencias", agencias), (rs, i) -> new OperacionesPendientesDetalleDTO(
                rs.getString("codigo_agencia"), rs.getString("nombre_agencia"),
                rs.getString("modulo_origen"), rs.getString("proceso_origen"),
                rs.getString("naturaleza"), rs.getObject("fecha_documento", LocalDate.class),
                rs.getInt("dias"), rs.getString("rango"), rs.getString("documento"),
                rs.getString("nombre_tercero"), rs.getString("concepto"),
                rs.getBigDecimal("valor_original"), rs.getBigDecimal("valor_ejecutado"),
                rs.getBigDecimal("saldo"), rs.getBigDecimal("porcentaje"), rs.getString("estado"),
                rs.getString("username"), rs.getString("nombre_completo"),
                rs.getObject("fecha_creacion", LocalDateTime.class),
                rs.getObject("fecha_edicion", LocalDateTime.class)
            ));
    }
}
