package co.assip.erp.contabilidad.dian.exogena.formato1010v9;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

@Repository
@RequiredArgsConstructor
public class Formato1010V9Repository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("""
            SELECT id_agencia, codigo_agencia, nombre_agencia
            FROM general.datos_agencias
            WHERE id_agencia IN (:ids) AND codigo_agencia <> '00'
            ORDER BY codigo_agencia
            """, Map.of("ids", ids));
    }

    public Map<String, Object> institucion() {
        return jdbc.queryForMap("""
            SELECT direccion_agencia FROM general.datos_agencias
            WHERE codigo_agencia = '00'
            """, Map.of());
    }

    public List<Map<String, Object>> periodos() {
        return jdbc.queryForList("""
            SELECT anio, mes, fecha_cierre
            FROM depositos.cierres_mensuales
            WHERE estado_cierre = 'C'
            ORDER BY anio DESC, mes DESC
            """, Map.of());
    }

    public List<Map<String, Object>> aportes(List<Integer> ids, int anio, int mes) {
        return jdbc.queryForList("""
            WITH aportes AS (
                SELECT d.id_datos_personal, SUM(d.saldo_cierre) AS saldo
                FROM depositos.cierres_mensuales c
                JOIN depositos.cierres_mensuales_detalle d USING (id_cierre_mensual)
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = d.id_forma_ahorro
                    AND f.id_agencia = d.id_agencia
                WHERE c.estado_cierre = 'C' AND c.anio = :anio AND c.mes = :mes
                    AND d.id_agencia IN (:ids) AND f.tipo_captacion_forma = '1'
                GROUP BY d.id_datos_personal
            )
            SELECT a.*, p.documento, p.tipo_persona, p.nombres,
                   p.primer_apellido, p.segundo_apellido, td.tipo_documento_dian,
                   td.tipo_dv, u.direccion, dep.codigo_departamento, ci.codigo_ciudad
            FROM aportes a
            LEFT JOIN hoja_vida.datos_personales p USING (id_datos_personal)
            LEFT JOIN catalogos.tipos_documentos td ON td.tipo_documento = p.tipo_documento
            LEFT JOIN LATERAL (
                SELECT u.* FROM hoja_vida.ubicaciones u
                WHERE u.id_datos_personal = p.id_datos_personal
                ORDER BY u.fecha_edicion DESC NULLS LAST, u.id_ubicacion DESC LIMIT 1
            ) u ON TRUE
            LEFT JOIN catalogos.departamentos dep ON dep.id_departamento = u.id_departamento
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad = u.id_ciudad
            ORDER BY td.tipo_documento_dian, p.documento
            """, Map.of("ids", ids, "anio", anio, "mes", mes));
    }
}
