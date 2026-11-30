package co.assip.erp.cartera.informes.edades_mora;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
@RequiredArgsConstructor
public class CarteraEdadesMoraRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<Map<String,Object>> agencias() {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias ORDER BY codigo_agencia", Map.of());
    }
    public List<Map<String,Object>> cortes() {
        return jdbc.queryForList("""
            SELECT fecha_corte, 'DEFINITIVO' AS estado FROM cartera.cierres_cartera c
            WHERE estado_cierre = 'C' AND EXISTS (SELECT 1 FROM cartera.cierres_cartera_resultados r WHERE r.id_cierre_cartera=c.id_cierre_cartera)
            ORDER BY fecha_corte DESC
            """, Map.of());
    }
    public List<Map<String,Object>> detalle(LocalDate fecha, Integer agencia, boolean consolidado, boolean actual) {
        String sql = actual ? """
WITH base AS (
 SELECT f.*, CASE WHEN f.proxima_fecha_capital IS NULL OR f.proxima_fecha_capital > :fecha THEN 0 ELSE GREATEST((EXTRACT(YEAR FROM CAST(:fecha AS date))::int-EXTRACT(YEAR FROM f.proxima_fecha_capital)::int)*360+(EXTRACT(MONTH FROM CAST(:fecha AS date))::int-EXTRACT(MONTH FROM f.proxima_fecha_capital)::int)*30+LEAST(EXTRACT(DAY FROM CAST(:fecha AS date))::int,30)-LEAST(EXTRACT(DAY FROM f.proxima_fecha_capital)::int,30),0) END AS dias_mora
 FROM cartera.vw_cartera_creditos_total f WHERE f.codigo_estado_cartera='A' AND f.saldo_actual>0
)
SELECT f.id_cartera_credito AS id_credito,a.codigo_agencia,a.nombre_agencia AS agencia,
f.pagare_cartera AS pagare, dp.documento,concat_ws(' ',dp.nombres,dp.primer_apellido,dp.segundo_apellido) AS asociado,
f.codigo_linea_credito AS codigo_linea_credito,
f.nombre_linea_credito AS descripcion_linea_credito,
f.codigo_linea_credito || ' - ' || f.nombre_linea_credito AS linea,
f.descripcion_clasificacion_credito AS clasificacion,f.valor_cuota,
f.ultima_fecha_capital,f.ultima_fecha_interes,f.proxima_fecha_capital,f.proxima_fecha_interes,
u.direccion,u.telefono,u.celular_uno,u.celular_dos,u.correo,ci.nombre_ciudad AS municipio,z.nombre_zona AS zona,sz.nombre_sub_zona AS subzona, f.saldo_actual,f.dias_mora,cm.codigo_edad_mora AS edad_de_mora
FROM base f JOIN general.datos_agencias a ON a.id_agencia=f.id_agencia
LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal=f.id_datos_personal
LEFT JOIN cartera.clasificaciones_mora cm ON cm.codigo_clasificacion_credito=f.codigo_clasificacion_credito AND f.dias_mora BETWEEN cm.dias_desde AND cm.dias_hasta AND cm.activo AND cm.vigencia_desde<=:fecha AND (cm.vigencia_hasta IS NULL OR cm.vigencia_hasta>=:fecha)
LEFT JOIN LATERAL (
    SELECT u.direccion,u.telefono,u.celular_uno,u.celular_dos,u.correo,u.id_ciudad,u.id_zona,u.id_sub_zona
    FROM hoja_vida.ubicaciones u WHERE u.id_datos_personal = f.id_datos_personal
    ORDER BY u.fecha_edicion DESC NULLS LAST,u.fecha_creacion DESC NULLS LAST,u.id_ubicacion DESC LIMIT 1
) u ON TRUE
LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad=u.id_ciudad
LEFT JOIN general.zonas z ON z.id_zona=u.id_zona
LEFT JOIN general.sub_zonas sz ON sz.id_sub_zona=u.id_sub_zona
WHERE a.codigo_agencia<>'00' AND (:consolidado OR f.id_agencia=:agencia)
            """ : """
SELECT f.id_cartera_credito AS id_credito,a.codigo_agencia,a.nombre_agencia AS agencia,
f.pagare_cartera AS pagare, f.documento,concat_ws(' ',f.nombres,f.primer_apellido,f.segundo_apellido) AS asociado,
f.codigo_linea_credito AS codigo_linea_credito,
f.nombre_linea_credito AS descripcion_linea_credito,
f.codigo_linea_credito || ' - ' || f.nombre_linea_credito AS linea,
f.descripcion_clasificacion_credito AS clasificacion,f.valor_cuota,
f.ultima_fecha_capital,f.ultima_fecha_interes,f.proxima_fecha_capital,f.proxima_fecha_interes,
u.direccion,u.telefono,u.celular_uno,u.celular_dos,u.correo,ci.nombre_ciudad AS municipio,z.nombre_zona AS zona,sz.nombre_sub_zona AS subzona, r.saldo_actual,r.dias_mora,r.edad_de_mora
FROM cartera.cierres_cartera c JOIN cartera.cierres_cartera_creditos f ON f.id_cierre_cartera=c.id_cierre_cartera
JOIN cartera.cierres_cartera_resultados r ON r.id_cierre_cartera=c.id_cierre_cartera AND r.id_cierre_cartera_credito=f.id_cierre_cartera_credito
JOIN general.datos_agencias a ON a.id_agencia=f.id_agencia
LEFT JOIN LATERAL (
    SELECT u.direccion,u.telefono,u.celular_uno,u.celular_dos,u.correo,u.id_ciudad,u.id_zona,u.id_sub_zona
    FROM hoja_vida.ubicaciones u WHERE u.id_datos_personal = f.id_datos_personal
    ORDER BY u.fecha_edicion DESC NULLS LAST,u.fecha_creacion DESC NULLS LAST,u.id_ubicacion DESC LIMIT 1
) u ON TRUE
LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad=u.id_ciudad
LEFT JOIN general.zonas z ON z.id_zona=u.id_zona
LEFT JOIN general.sub_zonas sz ON sz.id_sub_zona=u.id_sub_zona
WHERE c.fecha_corte=:fecha AND c.estado_cierre='C' AND a.codigo_agencia<>'00' AND (:consolidado OR f.id_agencia=:agencia) AND f.codigo_estado_cartera='A' AND r.saldo_actual>0
            """;
        return jdbc.queryForList(sql + " ORDER BY dias_mora DESC NULLS LAST, pagare", Map.of("fecha",fecha,"agencia",agencia,"consolidado",consolidado));
    }
}
