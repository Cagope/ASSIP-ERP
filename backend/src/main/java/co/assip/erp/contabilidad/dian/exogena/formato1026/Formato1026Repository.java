package co.assip.erp.contabilidad.dian.exogena.formato1026;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

@Repository
@RequiredArgsConstructor
public class Formato1026Repository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("""
            SELECT id_agencia, codigo_agencia, nombre_agencia
            FROM general.datos_agencias
            WHERE id_agencia IN (:ids) AND codigo_agencia <> '00'
            ORDER BY codigo_agencia
            """, Map.of("ids", ids));
    }

    // Todos los créditos del período, sin restricciones por estado o línea.
    public List<Map<String, Object>> creditos(List<Integer> ids, LocalDate inicio, LocalDate fin) {
        return jdbc.queryForList("""
            WITH acumulados AS (
                SELECT v.id_datos_personal, cc.codigo_clasificacion_dian,
                       SUM(v.valor_inicial_credito) AS valor_otorgado
                FROM cartera.vw_cartera_creditos_total v
                LEFT JOIN cartera.clasificaciones_creditos cc
                  ON cc.codigo_clasificacion_credito = v.codigo_clasificacion_credito
                WHERE v.id_agencia IN (:ids)
                  AND v.fecha_desembolso BETWEEN :inicio AND :fin
                GROUP BY v.id_datos_personal, cc.codigo_clasificacion_dian
            )
            SELECT a.*, p.documento, p.tipo_persona, p.nombres,
                   p.primer_apellido, p.segundo_apellido,
                   td.tipo_documento_dian, td.tipo_dv,
                   u.direccion, dep.codigo_departamento, c.codigo_ciudad
            FROM acumulados a
            LEFT JOIN hoja_vida.datos_personales p
              ON p.id_datos_personal = a.id_datos_personal
            LEFT JOIN catalogos.tipos_documentos td
              ON td.tipo_documento = p.tipo_documento
            LEFT JOIN LATERAL (
                SELECT u.* FROM hoja_vida.ubicaciones u
                WHERE u.id_datos_personal = p.id_datos_personal
                ORDER BY u.fecha_edicion DESC NULLS LAST, u.id_ubicacion DESC
                LIMIT 1
            ) u ON TRUE
            LEFT JOIN catalogos.departamentos dep
              ON dep.id_departamento = u.id_departamento
            LEFT JOIN catalogos.ciudades c ON c.id_ciudad = u.id_ciudad
            ORDER BY a.codigo_clasificacion_dian, td.tipo_documento_dian,
                     p.documento, a.id_datos_personal
            """, Map.of("ids", ids, "inicio", inicio, "fin", fin));
    }
}
