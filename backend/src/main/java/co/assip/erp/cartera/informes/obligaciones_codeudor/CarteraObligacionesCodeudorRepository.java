package co.assip.erp.cartera.informes.obligaciones_codeudor;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
@RequiredArgsConstructor
public class CarteraObligacionesCodeudorRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<Map<String,Object>> agencias() {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias ORDER BY codigo_agencia", Map.of());
    }
    public Map<String,List<Map<String,Object>>> filtros() {
        return Map.of(
            "clasificaciones", jdbc.queryForList("SELECT DISTINCT codigo_clasificacion_credito AS codigo, descripcion_clasificacion_credito AS descripcion FROM cartera.vw_cartera_creditos_total WHERE codigo_clasificacion_credito IS NOT NULL ORDER BY codigo", Map.of()),
            "zonas", jdbc.queryForList("SELECT codigo_zona AS codigo, nombre_zona AS descripcion FROM general.zonas ORDER BY codigo", Map.of()),
            "subzonas", jdbc.queryForList("SELECT z.codigo_zona AS zona, sz.codigo_sub_zona AS codigo, sz.nombre_sub_zona AS descripcion FROM general.sub_zonas sz JOIN general.zonas z ON z.id_zona=sz.id_zona ORDER BY zona,codigo", Map.of()),
            "municipios", jdbc.queryForList("SELECT codigo_ciudad AS codigo, nombre_ciudad AS descripcion FROM catalogos.ciudades ORDER BY descripcion", Map.of()),
            "lineas", jdbc.queryForList("SELECT DISTINCT codigo_linea_credito AS codigo, nombre_linea_credito AS descripcion FROM cartera.vw_cartera_creditos_total WHERE codigo_linea_credito IS NOT NULL ORDER BY codigo", Map.of()));
    }
    // Las obligaciones propias se limitan a las agencias autorizadas.
    public List<Map<String, Object>> detalle(Integer agencia, boolean consolidado,
            List<Integer> autorizadas, boolean accesoTotal, String estado,
            String clasificacion, String linea, String garantia, String zona,
            String subzona, String municipio, String documento, String propias, Integer cantidad) {
        return jdbc.queryForList("""
            WITH propios AS (
                SELECT id_datos_personal, COUNT(DISTINCT id_cartera_credito) AS creditos_propios,
                       SUM(saldo_actual) AS saldo_propio
                FROM cartera.vw_cartera_creditos_total
                WHERE codigo_estado_cartera = 'A' AND saldo_actual > 0
                  AND (:accesoTotal OR id_agencia IN (:autorizadas))
                GROUP BY id_datos_personal
            ), relaciones AS (
                SELECT DISTINCT f.id_datos_personal AS id_codeudor,
                    v.id_cartera_credito AS id_credito, v.codigo_agencia,
                    v.nombre_agencia AS agencia, v.pagare_cartera AS pagare,
                    dp.documento, concat_ws(' ', dp.nombres, dp.primer_apellido, dp.segundo_apellido) AS codeudor,
                    t.documento AS documento_titular,
                    concat_ws(' ', t.nombres, t.primer_apellido, t.segundo_apellido) AS titular,
                    v.descripcion_clasificacion_credito AS clasificacion,
                    v.nombre_linea_credito AS linea, v.descripcion_garantia_credito AS garantia,
                    v.descripcion_estado_cartera AS estado, v.valor_desembolsado,
                    v.saldo_actual, v.valor_cuota, v.edad_de_mora, v.edad_de_riesgo,
                    v.fecha_desembolso::text AS fecha_desembolso, v.fecha_final::text AS fecha_final,
                    ci.nombre_ciudad AS municipio, z.nombre_zona AS zona, sz.nombre_sub_zona AS subzona,
                    u.direccion, u.barrio, u.telefono, u.celular_uno, u.celular_dos, u.correo,
                    COALESCE(p.creditos_propios, 0) AS creditos_propios,
                    COALESCE(p.saldo_propio, 0) AS saldo_propio
                FROM cartera.obligaciones_fiadores f
                JOIN cartera.obligaciones_juridicas j ON j.id_obligacion_juridica = f.id_obligacion_juridica
                JOIN cartera.vw_cartera_creditos_total v ON v.id_agencia = j.id_agencia
                    AND v.id_linea_credito = j.id_linea_credito AND v.pagare_cartera = j.numero_pagare
                    AND v.id_datos_personal = j.id_datos_personal
                LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal = f.id_datos_personal
                LEFT JOIN hoja_vida.datos_personales t ON t.id_datos_personal = v.id_datos_personal
                LEFT JOIN LATERAL (
                    SELECT * FROM hoja_vida.ubicaciones u0
                    WHERE u0.id_datos_personal = f.id_datos_personal
                    ORDER BY u0.id_ubicacion DESC LIMIT 1
                ) u ON TRUE
                LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad = u.id_ciudad
                LEFT JOIN general.zonas z ON z.id_zona = u.id_zona
                LEFT JOIN general.sub_zonas sz ON sz.id_sub_zona = u.id_sub_zona
                LEFT JOIN propios p ON p.id_datos_personal = f.id_datos_personal
                WHERE j.activo = TRUE AND v.codigo_agencia <> '00'
                  AND (:consolidado OR v.id_agencia = :agencia)
                  AND (:estado = '' OR v.codigo_estado_cartera = :estado)
                  AND (:clasificacion = '' OR v.codigo_clasificacion_credito = :clasificacion)
                  AND (:linea = '' OR v.codigo_linea_credito = :linea)
                  AND (:garantia = '' OR v.tipo_garantia = :garantia)
                  AND (:zona = '' OR z.codigo_zona = :zona)
                  AND (:subzona = '' OR sz.codigo_sub_zona = :subzona)
                  AND (:municipio = '' OR ci.codigo_ciudad = :municipio)
                  AND (:documento = '' OR dp.documento = :documento)
                  AND (:propias = '' OR (:propias = 'SI' AND p.creditos_propios > 0)
                       OR (:propias = 'NO' AND p.id_datos_personal IS NULL))
            ), conteo AS (
                SELECT id_codeudor, COUNT(*) AS cantidad FROM relaciones GROUP BY id_codeudor
            )
            SELECT r.* FROM relaciones r JOIN conteo c USING (id_codeudor)
            WHERE (:cantidad = 0 OR c.cantidad = :cantidad)
            ORDER BY r.codeudor, r.documento, r.codigo_agencia, r.pagare
            """, Map.ofEntries(
                Map.entry("agencia", agencia), Map.entry("consolidado", consolidado),
                Map.entry("autorizadas", autorizadas.isEmpty() ? List.of(-1) : autorizadas),
                Map.entry("accesoTotal", accesoTotal), Map.entry("estado", estado),
                Map.entry("clasificacion", clasificacion), Map.entry("linea", linea),
                Map.entry("garantia", garantia), Map.entry("zona", zona),
                Map.entry("subzona", subzona), Map.entry("municipio", municipio),
                Map.entry("documento", documento), Map.entry("propias", propias),
                Map.entry("cantidad", cantidad)));
    }
}
