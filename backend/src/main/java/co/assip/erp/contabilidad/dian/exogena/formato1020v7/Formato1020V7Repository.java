package co.assip.erp.contabilidad.dian.exogena.formato1020v7;

import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

@Repository
@RequiredArgsConstructor
public class Formato1020V7Repository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("""
            SELECT id_agencia, codigo_agencia, nombre_agencia
            FROM general.datos_agencias
            WHERE id_agencia IN (:ids) AND codigo_agencia <> '00'
            ORDER BY codigo_agencia
            """, Map.of("ids", ids));
    }

    public List<Map<String, Object>> periodos(int id) {
        return jdbc.queryForList("""
            SELECT DISTINCT anio, mes
            FROM cdat.cierres_mensuales_cdats
            WHERE id_agencia = :id AND estado = 'GENERADO'
            ORDER BY anio DESC, mes DESC
            """, Map.of("id", id));
    }

    public List<Map<String, Object>> cierre(int id, LocalDate fecha) {
        return jdbc.queryForList("""
            SELECT d.*, p.tipo_documento, p.tipo_persona,
                   p.nombres, p.primer_apellido, p.segundo_apellido,
                   p.id_datos_personal AS persona_encontrada,
                   u.direccion, dep.codigo_departamento, c.codigo_ciudad
            FROM cdat.cierres_mensuales_cdats_detalle d
            JOIN cdat.cierres_mensuales_cdats h
              ON h.id_cierre_mensual_cdat = d.id_cierre_mensual_cdat
            LEFT JOIN LATERAL (
                SELECT p.* FROM hoja_vida.datos_personales p
                WHERE TRIM(p.documento) = TRIM(d.documento)
                ORDER BY (p.id_datos_personal = d.id_datos_personal) DESC,
                         p.id_datos_personal
                LIMIT 1
            ) p ON TRUE
            LEFT JOIN LATERAL (
                SELECT u.* FROM hoja_vida.ubicaciones u
                WHERE u.id_datos_personal = p.id_datos_personal
                ORDER BY u.fecha_edicion DESC NULLS LAST, u.id_ubicacion DESC
                LIMIT 1
            ) u ON TRUE
            LEFT JOIN catalogos.departamentos dep
              ON dep.id_departamento = u.id_departamento
            LEFT JOIN catalogos.ciudades c ON c.id_ciudad = u.id_ciudad
            WHERE h.id_agencia = :id AND h.fecha_corte = :fecha
              AND h.estado = 'GENERADO'
            ORDER BY d.codigo_cdat, d.id_cuenta_cdat
            """, Map.of("id", id, "fecha", fecha));
    }

    public List<Map<String, Object>> intereses(int id, LocalDate inicio, LocalDate fin) {
        return jdbc.queryForList("""
            SELECT e.id_cuenta_cdat,
                SUM(CASE WHEN e.tipo_movimiento = '005'
                    THEN COALESCE(e.valor_credito,0)-COALESCE(e.valor_debito,0)
                    ELSE 0 END) AS causados,
                SUM(CASE WHEN e.tipo_movimiento = '055'
                    OR (e.tipo_movimiento = '051' AND TRIM(e.tipo_comprobante) = 'XX')
                    THEN COALESCE(e.valor_debito,0) ELSE 0 END) AS pagados,
                SUM(CASE WHEN e.tipo_movimiento = '056'
                    THEN COALESCE(e.valor_debito,0)-COALESCE(e.valor_credito,0)
                    ELSE 0 END) AS retencion
            FROM cdat.extractos_cuentas_cdats e
            WHERE e.fecha_movimiento BETWEEN :inicio AND :fin
              AND EXISTS (
                SELECT 1 FROM cdat.cierres_mensuales_cdats_detalle d
                JOIN cdat.cierres_mensuales_cdats h
                  ON h.id_cierre_mensual_cdat = d.id_cierre_mensual_cdat
                WHERE h.id_agencia = :id AND h.fecha_corte = :fin
                  AND h.estado = 'GENERADO' AND d.id_cuenta_cdat = e.id_cuenta_cdat
              )
            GROUP BY e.id_cuenta_cdat
            """, Map.of("id", id, "inicio", inicio, "fin", fin));
    }

    public List<Map<String, Object>> auxiliares(int id, LocalDate inicio, LocalDate fin) {
        return jdbc.queryForList("""
            SELECT ac.*, p.documento
            FROM contabilidad.auxiliares_contables ac
            JOIN contabilidad.catalogo_cuentas cc
              ON cc.id_catalogo_cuenta = ac.id_catalogo_cuenta
            LEFT JOIN hoja_vida.datos_personales p
              ON p.id_datos_personal = ac.id_datos_personal
            WHERE ac.id_agencia = :id AND ac.fecha_auxiliar BETWEEN :inicio AND :fin
              AND cc.codigo_cuenta IN ('21100501','21101001')
            ORDER BY ac.id_auxiliar_contable
            """, Map.of("id", id, "inicio", inicio, "fin", fin));
    }

    public Map<String, Object> institucion() {
        return jdbc.queryForMap("""
            SELECT a.direccion_agencia, d.codigo_departamento, c.codigo_ciudad
            FROM general.datos_agencias a
            LEFT JOIN catalogos.departamentos d ON d.id_departamento = a.id_departamento
            LEFT JOIN catalogos.ciudades c ON c.id_ciudad = a.id_ciudad
            WHERE a.codigo_agencia = '00'
            """, Map.of());
    }
}
