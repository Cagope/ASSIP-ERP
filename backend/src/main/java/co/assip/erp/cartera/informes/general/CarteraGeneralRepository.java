package co.assip.erp.cartera.informes.general;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
@RequiredArgsConstructor
public class CarteraGeneralRepository {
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
    public List<Map<String,Object>> detalle(LocalDate corte, Integer agencia, boolean consolidado) {
        return jdbc.queryForList("""
            SELECT
                f.id_cartera_credito AS id_credito,
                a.codigo_agencia AS codigo_agencia,
                a.nombre_agencia AS agencia,
                f.pagare_cartera AS pagare,
                f.documento AS documento,
                concat_ws(' ',f.nombres,f.primer_apellido,f.segundo_apellido) AS asociado,
                f.codigo_linea_credito || ' - ' || f.nombre_linea_credito AS linea,
                f.descripcion_clasificacion_credito AS clasificacion,
                CASE f.tipo_garantia WHEN 'P' THEN 'PERSONAL' WHEN 'R' THEN 'REAL' ELSE 'SIN CLASIFICAR' END AS tipo_garantia,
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
                r.saldo_intereses_causados AS saldo_intereses_causados,
                r.saldo_intereses_contingentes AS saldo_intereses_contingentes,
                r.saldo_seguros AS saldo_seguros,
                r.saldo_alivios AS saldo_alivios,
                r.valor_costas_judiciales AS valor_costas_judiciales,
                r.valor_aportes_credito AS valor_aportes_credito,
                r.valor_garantias_credito AS valor_garantias_credito,
                r.deterioro_capital AS deterioro_capital,
                r.deterioro_intereses AS deterioro_intereses,
                r.deterioro_otros AS deterioro_otros,
                r.vea AS vea,
                r.pi AS pi,
                r.pdi AS pdi,
                r.perdida_esperada AS perdida_esperada,
                COALESCE(r.deterioro_capital,0)+COALESCE(r.deterioro_intereses,0)+COALESCE(r.deterioro_otros,0) AS deterioro_total,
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
            WHERE c.fecha_corte=:corte AND c.estado_cierre='C' AND a.codigo_agencia <> '00'
              AND (:consolidado OR f.id_agencia=:agencia)
              AND f.codigo_estado_cartera='A' AND r.saldo_actual>0
            ORDER BY a.codigo_agencia,f.codigo_linea_credito,f.pagare_cartera
            """, Map.of("corte",corte,"agencia",agencia,"consolidado",consolidado));
    }
}
