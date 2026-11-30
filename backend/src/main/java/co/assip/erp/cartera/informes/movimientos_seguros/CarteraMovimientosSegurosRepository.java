package co.assip.erp.cartera.informes.movimientos_seguros;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
@RequiredArgsConstructor
public class CarteraMovimientosSegurosRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<Map<String,Object>> agencias() {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias ORDER BY codigo_agencia", Map.of());
    }
    public Map<String,List<Map<String,Object>>> filtros() {
        return Map.of(
            "tipos", jdbc.queryForList("SELECT id_tipo_seguro::text AS codigo, nombre_tipo_seguro AS descripcion FROM cartera.tipos_seguros ORDER BY descripcion", Map.of()),
            "clasificaciones", jdbc.queryForList("SELECT DISTINCT codigo_clasificacion_credito AS codigo, descripcion_clasificacion_credito AS descripcion FROM cartera.vw_cartera_creditos_total WHERE codigo_clasificacion_credito IS NOT NULL ORDER BY codigo", Map.of()),
            "zonas", jdbc.queryForList("SELECT codigo_zona AS codigo, nombre_zona AS descripcion FROM general.zonas ORDER BY codigo", Map.of()),
            "subzonas", jdbc.queryForList("SELECT z.codigo_zona AS zona, sz.codigo_sub_zona AS codigo, sz.nombre_sub_zona AS descripcion FROM general.sub_zonas sz JOIN general.zonas z ON z.id_zona=sz.id_zona ORDER BY zona,codigo", Map.of()),
            "municipios", jdbc.queryForList("SELECT codigo_ciudad AS codigo, nombre_ciudad AS descripcion FROM catalogos.ciudades ORDER BY descripcion", Map.of()),
            "lineas", jdbc.queryForList("SELECT DISTINCT codigo_linea_credito AS codigo, nombre_linea_credito AS descripcion FROM cartera.vw_cartera_creditos_total WHERE codigo_linea_credito IS NOT NULL ORDER BY codigo", Map.of()));
    }
    public List<Map<String,Object>> detalle(LocalDate desde, LocalDate hasta, Integer agencia, boolean consolidado, String tipo, String estado, String seguro, String clasificacion, String linea, String garantia, String zona, String subzona, String municipio) {
        return jdbc.queryForList("""
            WITH movimientos AS (
                SELECT d.*, CASE
                    WHEN upper(trim(d.observacion_seguro)) = 'CAUSACION' THEN 'CAUSACION_HISTORICA'
                    WHEN upper(trim(d.observacion_seguro)) LIKE 'CAUSACION SEGURO CIERRE%' THEN 'CAUSACION_MENSUAL'
                    WHEN upper(trim(d.observacion_seguro)) LIKE 'CAUSACION EXTRAORDINARIA SEGURO%' THEN 'CAUSACION_EXTRAORDINARIA'
                    WHEN upper(trim(d.observacion_seguro)) = 'PAGOS' THEN 'PAGO_HISTORICO'
                    WHEN upper(trim(d.observacion_seguro)) = 'ABONO POR PAGO DE CUOTAS' THEN 'PAGO_CUOTAS'
                    WHEN upper(trim(d.observacion_seguro)) LIKE 'PAGO Y/O CORRECCION SEGURO CREDITO%' THEN 'PAGO_CORRECCION'
                    WHEN upper(trim(d.observacion_seguro)) LIKE 'REVERS%' THEN 'REVERSION'
                    WHEN upper(trim(d.observacion_seguro)) = 'MANTENIMIENTO' THEN 'MANTENIMIENTO'
                    ELSE 'OTROS'
                END AS tipo_movimiento
                FROM cartera.creditos_seguros_detalle d
                WHERE d.fecha_movimiento BETWEEN :desde AND :hasta
            )
            SELECT v.id_cartera_credito AS id_credito, v.id_datos_personal AS asociado_interno,
                v.codigo_agencia, v.nombre_agencia AS agencia, v.pagare_cartera AS pagare,
                dp.documento, concat_ws(' ',dp.nombres,dp.primer_apellido,dp.segundo_apellido) AS asociado,
                v.descripcion_clasificacion_credito AS clasificacion, v.nombre_linea_credito AS linea,
                CASE v.tipo_garantia WHEN 'P' THEN 'PERSONAL' WHEN 'R' THEN 'REAL' ELSE 'SIN CLASIFICAR' END AS garantia,
                v.codigo_estado_cartera AS estado, ci.nombre_ciudad AS municipio, z.nombre_zona AS zona,
                sz.nombre_sub_zona AS subzona, COALESCE(t.nombre_tipo_seguro,'SIN CLASIFICAR') AS seguro,
                d.fecha_movimiento::text AS fecha, to_char(d.fecha_movimiento,'YYYY-MM') AS periodo,
                d.tipo_movimiento, d.saldo_base, d.intereses_causados_base, d.otros_base, d.base_calculo,
                d.porcentaje_base_seguro, d.porcentaje_extraprima, d.porcentaje_aplicar,
                d.estado AS estado_movimiento, d.valor_debito, d.valor_credito, d.valor_debito - d.valor_credito AS neto, d.tipo_comprobante, d.numero_comprobante, d.observacion_seguro
            FROM movimientos d
            JOIN cartera.creditos_seguros s ON s.id_credito_seguro=d.id_credito_seguro
            JOIN cartera.vw_cartera_creditos_total v ON v.id_cartera_credito=s.id_cartera_credito
            LEFT JOIN cartera.tipos_seguros t ON t.id_tipo_seguro=s.id_tipo_seguro
            LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal=v.id_datos_personal
            LEFT JOIN hoja_vida.ubicaciones u ON u.id_datos_personal=v.id_datos_personal
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad=u.id_ciudad
            LEFT JOIN general.zonas z ON z.id_zona=u.id_zona
            LEFT JOIN general.sub_zonas sz ON sz.id_sub_zona=u.id_sub_zona
            WHERE d.tipo_movimiento IS NOT NULL AND v.codigo_agencia <> '00'
              AND (:consolidado OR v.id_agencia=:agencia)
              AND (:estado='' OR d.estado=:estado)
              AND (:tipo='' OR d.tipo_movimiento=:tipo)
              AND (:seguro='' OR s.id_tipo_seguro::text=:seguro)
              AND (:clasificacion='' OR v.codigo_clasificacion_credito=:clasificacion)
              AND (:linea='' OR v.codigo_linea_credito=:linea)
              AND (:garantia='' OR v.tipo_garantia=:garantia)
              AND (:zona='' OR z.codigo_zona=:zona)
              AND (:subzona='' OR sz.codigo_sub_zona=:subzona)
              AND (:municipio='' OR ci.codigo_ciudad=:municipio)
            ORDER BY d.fecha_movimiento,v.codigo_agencia,v.pagare_cartera,d.id_credito_seguro_detalle
            """, Map.ofEntries(Map.entry("desde",desde),Map.entry("hasta",hasta),Map.entry("agencia",agencia),Map.entry("consolidado",consolidado),Map.entry("tipo",tipo),Map.entry("estado",estado),Map.entry("seguro",seguro),Map.entry("clasificacion",clasificacion),Map.entry("linea",linea),Map.entry("garantia",garantia),Map.entry("zona",zona),Map.entry("subzona",subzona),Map.entry("municipio",municipio)));
    }
}
