package co.assip.erp.cartera.informes.garantias;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
@RequiredArgsConstructor
public class CarteraGarantiasRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<Map<String,Object>> agencias() {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias ORDER BY codigo_agencia", Map.of());
    }
    public Map<String,List<Map<String,Object>>> filtros() {
        return Map.of(
            "clasificaciones", jdbc.queryForList("SELECT DISTINCT codigo_clasificacion_credito AS codigo, descripcion_clasificacion_credito AS descripcion FROM cartera.vw_cartera_creditos_total WHERE codigo_clasificacion_credito IS NOT NULL ORDER BY codigo", Map.of()),
            "garantias", jdbc.queryForList("SELECT DISTINCT codigo, descripcion FROM (SELECT codigo_garantia_credito AS codigo, descripcion_garantia_credito AS descripcion FROM cartera.vw_cartera_creditos_total UNION SELECT codigo_garantia_credito, descripcion_garantia_credito FROM cartera.cierres_cartera_creditos) g WHERE codigo IS NOT NULL ORDER BY codigo", Map.of()),
            "subgarantias", jdbc.queryForList("SELECT DISTINCT codigo, descripcion FROM (SELECT codigo_subgarantia AS codigo, descripcion_subgarantia AS descripcion FROM cartera.subgarantias_creditos UNION SELECT codigo_subgarantia, descripcion_subgarantia FROM cartera.cierres_cartera_creditos) g WHERE codigo IS NOT NULL ORDER BY codigo", Map.of()),
            "lineas", jdbc.queryForList("SELECT DISTINCT codigo_linea_credito AS codigo, nombre_linea_credito AS descripcion FROM cartera.vw_cartera_creditos_total WHERE codigo_linea_credito IS NOT NULL ORDER BY codigo", Map.of()));
    }
    public List<Map<String,Object>> cortes() {
        return jdbc.queryForList("""
            SELECT fecha_corte, 'DEFINITIVO' AS estado FROM cartera.cierres_cartera c
            WHERE estado_cierre = 'C' AND EXISTS (SELECT 1 FROM cartera.cierres_cartera_resultados r WHERE r.id_cierre_cartera=c.id_cierre_cartera)
            ORDER BY fecha_corte DESC
            """, Map.of());
    }
    public List<Map<String,Object>> detalle(LocalDate fecha, Integer agencia, boolean consolidado, boolean actual, String clasificacion, String linea, String garantia, String codigoGarantia, String subgarantia) {
        String sql = actual ? """
            SELECT v.id_cartera_credito AS id_credito, v.codigo_agencia, v.nombre_agencia AS agencia,
                v.descripcion_clasificacion_credito AS clasificacion, v.codigo_linea_credito,
                v.nombre_linea_credito AS descripcion_linea_credito, v.pagare_cartera AS pagare,
                dp.documento, concat_ws(' ',dp.nombres,dp.primer_apellido,dp.segundo_apellido) AS asociado,
                v.id_datos_personal AS asociado_interno,
                v.valor_cuota, v.saldo_actual, v.abonos_pendientes, v.saldo_neto_pendiente,
                v.fecha_desembolso, v.fecha_final, v.valor_desembolsado, v.plazo, v.tasa_nominal_anual, v.tasa_efectiva_anual,
                v.ultima_fecha_capital, v.ultima_fecha_interes, v.edad_de_mora, v.edad_de_riesgo, v.edad_contable,
                CASE v.tipo_garantia WHEN 'P' THEN 'PERSONAL' WHEN 'R' THEN 'REAL' ELSE 'SIN CLASIFICAR' END AS tipo_garantia,
                v.codigo_garantia_credito AS codigo_garantia, cc.codigo_subgarantia, v.proxima_fecha_capital, v.proxima_fecha_interes,
                v.descripcion_garantia_credito AS garantia, sg.descripcion_subgarantia AS subgarantia,
                v.descripcion_destino_economico AS destino, v.nombre_ente_aprobacion AS ente_aprobador,
                v.descripcion_forma_pago AS forma_pago, ci.nombre_ciudad AS municipio,
                z.nombre_zona AS zona, CASE WHEN sz.id_sub_zona IS NOT NULL THEN concat_ws(' - ',z.nombre_zona,sz.nombre_sub_zona) END AS subzona
            FROM cartera.vw_cartera_creditos_total v
            LEFT JOIN cartera.carteras_creditos cc ON cc.id_cartera_credito=v.id_cartera_credito
            LEFT JOIN cartera.subgarantias_creditos sg ON sg.codigo_subgarantia=cc.codigo_subgarantia
            LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal=v.id_datos_personal
            LEFT JOIN hoja_vida.ubicaciones u ON u.id_datos_personal=v.id_datos_personal
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad=u.id_ciudad
            LEFT JOIN general.zonas z ON z.id_zona=u.id_zona
            LEFT JOIN general.sub_zonas sz ON sz.id_sub_zona=u.id_sub_zona
            WHERE v.codigo_estado_cartera = 'A' AND v.saldo_actual > 0 AND v.codigo_agencia <> '00'
                AND (:consolidado OR v.id_agencia=:agencia)
                AND (:clasificacion='' OR v.codigo_clasificacion_credito=:clasificacion)
                AND (:linea='' OR v.codigo_linea_credito=:linea)
                AND (:garantia='' OR v.tipo_garantia=:garantia)
                AND (:codigoGarantia='' OR v.codigo_garantia_credito=:codigoGarantia)
                AND (:subgarantia='' OR cc.codigo_subgarantia=:subgarantia)
            ORDER BY v.codigo_agencia, v.codigo_linea_credito, v.pagare_cartera
            
            """ : """
            SELECT
                f.id_cartera_credito AS id_credito,
                a.codigo_agencia AS codigo_agencia,
                a.nombre_agencia AS agencia,
                f.pagare_cartera AS pagare,
                f.documento AS documento,
                concat_ws(' ',f.nombres,f.primer_apellido,f.segundo_apellido) AS asociado,
                f.codigo_linea_credito, f.nombre_linea_credito AS descripcion_linea_credito,
                f.descripcion_clasificacion_credito AS clasificacion,
                CASE f.tipo_garantia WHEN 'P' THEN 'PERSONAL' WHEN 'R' THEN 'REAL' ELSE 'SIN CLASIFICAR' END AS tipo_garantia,
                f.codigo_garantia_credito AS codigo_garantia, f.codigo_subgarantia,
                r.valor_aportes_credito, r.valor_garantias_credito, r.valor_fondos_garantias, r.vea,
                f.descripcion_garantia_credito AS garantia,
                f.descripcion_subgarantia AS subgarantia,
                f.descripcion_destino_economico AS destino,
                ci.nombre_ciudad AS municipio,
                z.nombre_zona AS zona,
                concat_ws(' - ',z.nombre_zona,sz.nombre_sub_zona) AS subzona,
                f.descripcion_estado_cartera AS estado_cartera,
                f.descripcion_estado_juridico AS estado_juridico,
                f.descripcion_forma_pago AS forma_pago,
                CASE WHEN f.credito_reestructurado THEN 'SÍ' WHEN NOT f.credito_reestructurado THEN 'NO' ELSE 'SIN CLASIFICAR' END AS reestructurado,
                f.descripcion_modalidad_interes AS modalidad,
                f.plazo AS plazo,
                f.tasa_nominal_anual AS tasa_nominal_anual,
                f.tasa_efectiva_anual AS tasa_efectiva_anual,
                f.valor_cuota AS valor_cuota,
                f.valor_desembolsado AS valor_desembolsado,
                f.fecha_desembolso AS fecha_desembolso,
                f.fecha_final AS fecha_final,
                f.ultima_fecha_capital AS ultima_fecha_capital,
                f.ultima_fecha_interes AS ultima_fecha_interes,
                f.proxima_fecha_capital AS proxima_fecha_capital,
                f.proxima_fecha_interes AS proxima_fecha_interes,
                r.dias_mora AS dias_mora,
                r.edad_de_mora AS edad_de_mora,
                r.edad_de_riesgo AS edad_de_riesgo,
                r.edad_contable AS edad_contable,
                r.edad_de_homologacion AS edad_de_homologacion,
                r.edad_de_pe AS edad_de_pe,
                r.saldo_actual AS saldo_actual,
                f.id_datos_personal AS asociado_interno
            FROM cartera.cierres_cartera c
            JOIN cartera.cierres_cartera_creditos f ON f.id_cierre_cartera=c.id_cierre_cartera
            JOIN cartera.cierres_cartera_resultados r ON r.id_cierre_cartera=c.id_cierre_cartera AND r.id_cierre_cartera_credito=f.id_cierre_cartera_credito
            JOIN general.datos_agencias a ON a.id_agencia=f.id_agencia
            LEFT JOIN hoja_vida.cierres_hoja_vida h ON h.fecha_corte=c.fecha_corte
            LEFT JOIN hoja_vida.cierres_hoja_vida_personas p ON p.id_cierre_hoja_vida=h.id_cierre_hoja_vida AND p.id_datos_personal=f.id_datos_personal
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad=p.id_ciudad
            LEFT JOIN general.zonas z ON z.id_zona=p.id_zona
            LEFT JOIN general.sub_zonas sz ON sz.id_sub_zona=p.id_sub_zona
            WHERE c.fecha_corte=:fecha AND c.estado_cierre='C' AND a.codigo_agencia <> '00'
              AND (:consolidado OR f.id_agencia=:agencia)
              AND f.codigo_estado_cartera='A' AND r.saldo_actual>0
            AND (:clasificacion='' OR f.codigo_clasificacion_credito=:clasificacion)
            AND (:linea='' OR f.codigo_linea_credito=:linea)
            AND (:garantia='' OR f.tipo_garantia=:garantia)
                AND (:codigoGarantia='' OR f.codigo_garantia_credito=:codigoGarantia)
                AND (:subgarantia='' OR f.codigo_subgarantia=:subgarantia)
            ORDER BY a.codigo_agencia,f.codigo_linea_credito,f.pagare_cartera
            
            """;
        return jdbc.queryForList(sql, Map.of("fecha",fecha,"agencia",agencia,"consolidado",consolidado,"clasificacion",clasificacion,"linea",linea,"garantia",garantia,"codigoGarantia",codigoGarantia,"subgarantia",subgarantia));
    }
}
