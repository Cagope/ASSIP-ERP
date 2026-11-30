package co.assip.erp.cartera.informes.vencimientos;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
@RequiredArgsConstructor
public class CarteraVencimientosRepository {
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
                v.id_datos_personal AS asociado_interno,
                u.telefono, u.celular_uno, u.celular_dos, u.correo, u.direccion, u.barrio,
                v.proxima_fecha_capital, v.proxima_fecha_interes,
                CASE WHEN v.proxima_fecha_capital BETWEEN :desde AND :hasta AND v.proxima_fecha_interes BETWEEN :desde AND :hasta THEN LEAST(v.proxima_fecha_capital,v.proxima_fecha_interes)
                     WHEN v.proxima_fecha_capital BETWEEN :desde AND :hasta THEN v.proxima_fecha_capital ELSE v.proxima_fecha_interes END AS fecha_vencimiento,
                CASE WHEN v.proxima_fecha_capital BETWEEN :desde AND :hasta AND v.proxima_fecha_interes BETWEEN :desde AND :hasta THEN 'CAPITAL E INTERESES'
                     WHEN v.proxima_fecha_capital BETWEEN :desde AND :hasta THEN 'CAPITAL' ELSE 'INTERESES' END AS concepto_vencimiento,
                v.valor_cuota, v.saldo_actual, v.abonos_pendientes, v.saldo_neto_pendiente,
                v.fecha_desembolso, v.fecha_final, v.valor_desembolsado, v.plazo, v.tasa_nominal_anual, v.tasa_efectiva_anual,
                v.ultima_fecha_capital, v.ultima_fecha_interes, v.edad_de_mora, v.edad_de_riesgo,
                CASE v.tipo_garantia WHEN 'P' THEN 'PERSONAL' WHEN 'R' THEN 'REAL' ELSE 'SIN CLASIFICAR' END AS tipo_garantia,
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
            WHERE (v.proxima_fecha_capital BETWEEN :desde AND :hasta OR v.proxima_fecha_interes BETWEEN :desde AND :hasta)
                AND v.codigo_estado_cartera = 'A' AND v.saldo_actual > 0 AND v.codigo_agencia <> '00'
                AND (:consolidado OR v.id_agencia=:agencia)
                AND (:clasificacion='' OR v.codigo_clasificacion_credito=:clasificacion)
                AND (:linea='' OR v.codigo_linea_credito=:linea)
                AND (:garantia='' OR v.tipo_garantia=:garantia)
            ORDER BY fecha_vencimiento, v.codigo_agencia, v.codigo_linea_credito, v.pagare_cartera
            """, Map.of("desde",desde,"hasta",hasta,"agencia",agencia,"consolidado",consolidado,
                "clasificacion",clasificacion,"linea",linea,"garantia",garantia));
    }
}
