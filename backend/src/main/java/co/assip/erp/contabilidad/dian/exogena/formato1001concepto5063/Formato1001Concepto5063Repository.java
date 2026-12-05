package co.assip.erp.contabilidad.dian.exogena.formato1001concepto5063;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

@Repository
@RequiredArgsConstructor
public class Formato1001Concepto5063Repository {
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


    public List<Map<String, Object>> rendimientos(List<Integer> ids, int anio, java.math.BigDecimal tope) {
        return jdbc.queryForList("""
            WITH acumulados AS (
                SELECT c.id_datos_personal,
                       SUM(CASE WHEN TRIM(e.tipo_movimiento) = '005'
                           THEN COALESCE(e.valor_credito, 0) - COALESCE(e.valor_debito, 0)
                           ELSE 0 END) AS intereses,
                       SUM(CASE WHEN TRIM(e.tipo_movimiento) = '556'
                           THEN COALESCE(e.valor_debito, 0) - COALESCE(e.valor_credito, 0)
                           ELSE 0 END) AS retencion
                FROM depositos.extractos_cuentas_ahorros e
                JOIN depositos.cuentas_ahorro c ON c.id_cuenta_ahorro = e.id_cuenta_ahorro
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = c.id_forma_ahorro
                    AND f.id_agencia = c.id_agencia
                WHERE c.id_agencia IN (:ids)
                    AND TRIM(f.codigo_forma) <> '01'
                    AND TRIM(e.tipo_movimiento) IN ('005', '556')
                    AND e.fecha_movimiento >= :inicio
                    AND e.fecha_movimiento < :fin
                GROUP BY c.id_datos_personal
            )
            SELECT a.*, p.documento, p.tipo_persona, p.nombres,
                   p.primer_apellido, p.segundo_apellido, td.tipo_documento_dian,
                   td.tipo_dv, u.direccion, dep.codigo_departamento, ci.codigo_ciudad
            FROM acumulados a
            LEFT JOIN hoja_vida.datos_personales p USING (id_datos_personal)
            LEFT JOIN catalogos.tipos_documentos td ON td.tipo_documento = p.tipo_documento
            LEFT JOIN LATERAL (
                SELECT u.* FROM hoja_vida.ubicaciones u
                WHERE u.id_datos_personal = p.id_datos_personal
                ORDER BY u.fecha_edicion DESC NULLS LAST, u.id_ubicacion DESC LIMIT 1
            ) u ON TRUE
            LEFT JOIN catalogos.departamentos dep ON dep.id_departamento = u.id_departamento
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad = u.id_ciudad
            WHERE (a.intereses > 0 AND a.intereses >= :tope)
                OR a.retencion > 0
            ORDER BY td.tipo_documento_dian, p.documento
            """, Map.of("ids", ids, "inicio", LocalDate.of(anio, 1, 1), "fin", LocalDate.of(anio + 1, 1, 1), "tope", tope));
    }
}
