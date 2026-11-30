package co.assip.erp.cartera.informes.prorrogas;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
@RequiredArgsConstructor
public class CarteraProrrogasRepository {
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
    public List<Map<String,Object>> detalle(LocalDate desde, LocalDate hasta, Integer agencia, boolean consolidado, boolean actual, String clasificacion, String linea, String garantia, String zona, String estado) {
        String sql = """

            SELECT p.numero_prorroga, p.fecha_prorroga, p.dias_prorroga, p.meses_prorroga, p.proxima_fecha_capital_anterior, p.proxima_fecha_interes_anterior, p.fecha_vencimiento_anterior, p.plazo_anterior, p.proxima_fecha_capital_nueva, p.proxima_fecha_interes_nueva, p.fecha_vencimiento_nueva, p.plazo_nuevo, p.valor_interes_corriente, p.valor_interes_mora, p.valor_seguro, p.valor_aportes, p.valor_fondo_garantia, p.valor_otros_conceptos, p.valor_total_pagado, p.tipo_comprobante, p.numero_comprobante, p.fecha_comprobante, p.estado_prorroga, p.observacion, v.id_cartera_credito AS id_credito, CASE WHEN :actual THEN v.codigo_agencia ELSE COALESCE(a.codigo_agencia,v.codigo_agencia) END AS codigo_agencia, CASE WHEN :actual THEN v.nombre_agencia ELSE COALESCE(a.nombre_agencia,v.nombre_agencia) END AS agencia,
                v.descripcion_clasificacion_credito AS clasificacion, v.codigo_linea_credito,
                v.nombre_linea_credito AS descripcion_linea_credito, v.pagare_cartera AS pagare,
                dp.documento, concat_ws(' ',dp.nombres,dp.primer_apellido,dp.segundo_apellido) AS asociado,
                v.id_datos_personal AS asociado_interno,
                v.descripcion_estado_cartera AS estado_credito, v.valor_cuota, v.saldo_actual, v.abonos_pendientes, v.saldo_neto_pendiente,
                v.fecha_desembolso, v.fecha_final, v.valor_desembolsado, v.plazo, v.tasa_nominal_anual, v.tasa_efectiva_anual,
                v.ultima_fecha_capital, v.ultima_fecha_interes, v.edad_de_mora, v.edad_de_riesgo, v.edad_contable,
                CASE v.tipo_garantia WHEN 'P' THEN 'PERSONAL' WHEN 'R' THEN 'REAL' ELSE 'SIN CLASIFICAR' END AS tipo_garantia,
                v.codigo_garantia_credito AS codigo_garantia, cc.codigo_subgarantia, v.proxima_fecha_capital, v.proxima_fecha_interes,
                v.descripcion_garantia_credito AS garantia, sg.descripcion_subgarantia AS subgarantia,
                v.descripcion_destino_economico AS destino, v.nombre_ente_aprobacion AS ente_aprobador,
                v.descripcion_forma_pago AS forma_pago, ci.nombre_ciudad AS municipio,
                z.codigo_zona, z.nombre_zona AS zona, sz.codigo_sub_zona AS codigo_subzona, sz.nombre_sub_zona AS subzona
            FROM cartera.vw_cartera_creditos_total v
            LEFT JOIN cartera.creditos_prorrogas p ON p.id_cartera_credito=v.id_cartera_credito
                AND (NOT :actual OR p.estado_prorroga IN ('A','C'))
            LEFT JOIN general.datos_agencias a ON a.id_agencia=p.id_agencia
 LEFT JOIN cartera.carteras_creditos cc ON cc.id_cartera_credito=v.id_cartera_credito
            LEFT JOIN cartera.subgarantias_creditos sg ON sg.codigo_subgarantia=cc.codigo_subgarantia
            LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal=v.id_datos_personal
            LEFT JOIN hoja_vida.ubicaciones u ON u.id_datos_personal=v.id_datos_personal
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad=u.id_ciudad
            LEFT JOIN general.zonas z ON z.id_zona=u.id_zona
            LEFT JOIN general.sub_zonas sz ON sz.id_sub_zona=u.id_sub_zona
            WHERE v.codigo_agencia <> '00'
                AND (:consolidado OR (CASE WHEN :actual THEN v.id_agencia ELSE COALESCE(p.id_agencia,v.id_agencia) END)=:agencia)
 AND ((:actual AND v.codigo_estado_cartera='A' AND v.saldo_actual>0) OR (NOT :actual AND p.fecha_prorroga BETWEEN :desde AND :hasta AND (:estado='' OR p.estado_prorroga=:estado)))
                AND (:clasificacion='' OR v.codigo_clasificacion_credito=:clasificacion)
                AND (:linea='' OR v.codigo_linea_credito=:linea)
                AND (:garantia='' OR v.tipo_garantia=:garantia)
                AND (:zona='' OR z.codigo_zona=:zona)
                
                
            ORDER BY v.codigo_agencia, v.pagare_cartera,p.fecha_prorroga,p.numero_prorroga,p.id_credito_prorroga
            
                        """;
        return jdbc.queryForList(sql, Map.of("desde",desde,"hasta",hasta,"agencia",agencia,"consolidado",consolidado,"actual",actual,"clasificacion",clasificacion,"linea",linea,"garantia",garantia,"zona",zona,"estado",estado));
    }
}
