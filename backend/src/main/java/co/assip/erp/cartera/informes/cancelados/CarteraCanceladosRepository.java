package co.assip.erp.cartera.informes.cancelados;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
@RequiredArgsConstructor
public class CarteraCanceladosRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<Map<String,Object>> agencias() {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias ORDER BY codigo_agencia", Map.of());
    }
    public Map<String,List<Map<String,Object>>> filtros() {
        return Map.of(
            "clasificaciones", jdbc.queryForList("SELECT DISTINCT codigo_clasificacion_credito AS codigo, descripcion_clasificacion_credito AS descripcion FROM cartera.vw_cartera_creditos_total WHERE codigo_clasificacion_credito IS NOT NULL ORDER BY codigo", Map.of()),
            "lineas", jdbc.queryForList("SELECT DISTINCT codigo_linea_credito AS codigo, nombre_linea_credito AS descripcion FROM cartera.vw_cartera_creditos_total WHERE codigo_linea_credito IS NOT NULL ORDER BY codigo", Map.of()));
    }
    public List<Map<String,Object>> detalle(LocalDate desde, LocalDate hasta, Integer agencia, boolean consolidado,
            String clasificacion, String linea, String garantia) {
        return jdbc.queryForList("""
            SELECT v.id_cartera_credito AS id_credito, v.codigo_agencia, v.nombre_agencia AS agencia,
                v.descripcion_clasificacion_credito AS clasificacion, v.codigo_linea_credito,
                v.nombre_linea_credito AS descripcion_linea_credito, v.pagare_cartera AS pagare,
                dp.documento, concat_ws(' ',dp.nombres,dp.primer_apellido,dp.segundo_apellido) AS asociado,
                v.id_datos_personal AS asociado_interno, e.id_extracto_cartera, e.fecha_contable, e.fecha_pago, e.estado, e.tipo_comprobante, e.numero_comprobante, e.observacion_pago,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.valor_capital, 0) AS valor_capital,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.valor_interes_causado, 0) AS valor_interes_causado,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.valor_interes_ingreso, 0) AS valor_interes_ingreso,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.valor_interes_anticipado, 0) AS valor_interes_anticipado,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.valor_interes_mora, 0) AS valor_interes_mora,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.valor_seguro, 0) AS valor_seguro,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.valor_aportes, 0) AS valor_aportes,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.valor_papeleria, 0) AS valor_papeleria,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.valor_fondo_garantia, 0) AS valor_fondo_garantia,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.otros_valores, 0) AS otros_valores,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.pago_efectivo, 0) AS pago_efectivo,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.pago_cheques, 0) AS pago_cheques,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.pago_notas, 0) AS pago_notas,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.pago_consignacion, 0) AS pago_consignacion,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.pago_pse, 0) AS pago_pse,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.otro_pago, 0) AS otro_pago,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * COALESCE(e.abonos_pendientes, 0) AS abonos_pendientes,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * (COALESCE(e.valor_capital, 0) + COALESCE(e.valor_interes_causado, 0) + COALESCE(e.valor_interes_ingreso, 0) + COALESCE(e.valor_interes_anticipado, 0) + COALESCE(e.valor_interes_mora, 0) + COALESCE(e.valor_seguro, 0) + COALESCE(e.valor_aportes, 0) + COALESCE(e.valor_papeleria, 0) + COALESCE(e.valor_fondo_garantia, 0) + COALESCE(e.otros_valores, 0)) AS total_conceptos,
                (CASE WHEN e.estado = 'V' THEN -1 ELSE 1 END) * (COALESCE(e.pago_efectivo, 0) + COALESCE(e.pago_cheques, 0) + COALESCE(e.pago_notas, 0) + COALESCE(e.pago_consignacion, 0) + COALESCE(e.pago_pse, 0) + COALESCE(e.otro_pago, 0)) AS total_medios,
                v.valor_desembolsado, v.fecha_desembolso,
                e.fecha_pago - v.fecha_desembolso AS dias_permanencia,
                e.fecha_pago - v.fecha_final AS dias_vencimiento,
                CASE WHEN e.fecha_pago < v.fecha_final THEN 'ANTICIPADA'
                     WHEN e.fecha_pago = v.fecha_final THEN 'AL VENCIMIENTO'
                     WHEN e.fecha_pago > v.fecha_final THEN 'POSTERIOR'
                     ELSE 'SIN DETERMINAR' END AS tipo_cancelacion,
                v.plazo, v.tasa_nominal_anual, v.tasa_efectiva_anual, v.valor_cuota, v.fecha_final,
                CASE v.tipo_garantia WHEN 'P' THEN 'PERSONAL' WHEN 'R' THEN 'REAL' ELSE 'SIN CLASIFICAR' END AS tipo_garantia,
                v.descripcion_garantia_credito AS garantia, sg.descripcion_subgarantia AS subgarantia,
                v.descripcion_destino_economico AS destino, v.nombre_ente_aprobacion AS ente_aprobador,
                v.descripcion_forma_pago AS forma_pago, ci.nombre_ciudad AS municipio,
                z.nombre_zona AS zona, CASE WHEN sz.id_sub_zona IS NOT NULL THEN concat_ws(' - ',z.nombre_zona,sz.nombre_sub_zona) END AS subzona
            FROM cartera.vw_cartera_creditos_total v
            JOIN LATERAL (
                SELECT ex.* FROM cartera.extractos_cartera ex
                WHERE ex.id_cartera_credito = v.id_cartera_credito
                  AND ex.estado = 'A' AND ex.valor_capital > 0
                  AND ex.fecha_contable IS NOT NULL
                ORDER BY ex.fecha_contable DESC, ex.id_extracto_cartera DESC
                LIMIT 1
            ) e ON TRUE
            LEFT JOIN cartera.carteras_creditos cc ON cc.id_cartera_credito=v.id_cartera_credito
            LEFT JOIN cartera.subgarantias_creditos sg ON sg.codigo_subgarantia=cc.codigo_subgarantia
            LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal=v.id_datos_personal
            LEFT JOIN hoja_vida.ubicaciones u ON u.id_datos_personal=v.id_datos_personal
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad=u.id_ciudad
            LEFT JOIN general.zonas z ON z.id_zona=u.id_zona
            LEFT JOIN general.sub_zonas sz ON sz.id_sub_zona=u.id_sub_zona
            WHERE e.fecha_contable BETWEEN :desde AND :hasta
                AND v.codigo_estado_cartera = 'C' AND v.codigo_agencia <> '00'
                AND (:consolidado OR v.id_agencia=:agencia)
                AND (:clasificacion='' OR v.codigo_clasificacion_credito=:clasificacion)
                AND (:linea='' OR v.codigo_linea_credito=:linea)
                AND (:garantia='' OR v.tipo_garantia=:garantia)
            ORDER BY e.fecha_contable, v.codigo_agencia, v.codigo_linea_credito, v.pagare_cartera
            """, Map.of("desde",desde,"hasta",hasta,"agencia",agencia,"consolidado",consolidado,
                "clasificacion",clasificacion,"linea",linea,"garantia",garantia));
    }
}
