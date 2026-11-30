package co.assip.erp.sarlaft.informes.movimientos_inusuales;

import co.assip.erp.sarlaft.informes.movimientos_inusuales.dto.InformeMovimientosInusualesDTO;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class MovimientosInusualesRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public MovimientosInusualesRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<InformeMovimientosInusualesDTO> informeMovimientosInusuales(Map<String, Object> filtros) {

        // Validar fechas
        String inicio = Optional.ofNullable(filtros.get("fecha_inicio"))
                .map(Object::toString)
                .orElseThrow(() -> new IllegalArgumentException("fecha_inicio es obligatoria"));

        String fin = Optional.ofNullable(filtros.get("fecha_fin"))
                .map(Object::toString)
                .orElseThrow(() -> new IllegalArgumentException("fecha_fin es obligatoria"));

        Map<String, Object> params = new HashMap<>();
        params.put("inicio", inicio);
        params.put("fin", fin);

        // ===============================
        //   SQL PRINCIPAL
        // ===============================
        String sql = """
        WITH movimientos AS (
            SELECT
                dp.id_datos_personal,
                dp.documento,
                (dp.nombres || ' ' || dp.primer_apellido || ' ' ||
                 COALESCE(dp.segundo_apellido,'')) AS nombre_completo,

                fi.valor_salario +
                fi.ingresos_arriendo +
                fi.ingresos_comisiones +
                fi.otros_ingresos AS ingresos_mensuales,

                fi.egresos_familiares +
                fi.egresos_arriendo +
                fi.egresos_credito +
                fi.otros_egresos AS egresos_mensuales,

                z.nombre_zona,
                sz.nombre_sub_zona,

                v.nombre_agencia,
                v.saldo_actual_cuenta AS saldo_aportes,

                COALESCE(SUM(CASE 
                     WHEN tm.accion_movimiento = 'S' THEN e.valor_debito 
                     ELSE 0 END),0) AS total_consignaciones

            FROM reporting.vw_hoja_vida_general_total_reciente hv
            JOIN hoja_vida.datos_personales dp 
                ON dp.id_datos_personal = hv.id_datos_personal

            LEFT JOIN hoja_vida.financieros fi 
                ON fi.id_datos_personal = hv.id_datos_personal

            LEFT JOIN hoja_vida.ubicaciones ub 
                ON ub.id_datos_personal = dp.id_datos_personal
            LEFT JOIN general.sub_zonas sz 
                ON sz.id_sub_zona = ub.id_sub_zona
            LEFT JOIN general.zonas z 
                ON z.id_zona = sz.id_zona

            LEFT JOIN depositos.vw_depositos_cuentas_ahorro_total v
                ON v.id_datos_personal = dp.id_datos_personal
               AND EXISTS (
                   SELECT 1
                   FROM depositos.formas_ahorro fa
                   WHERE fa.id_forma_ahorro = v.id_forma_ahorro
                     AND fa.codigo_forma = '01'
               )

            LEFT JOIN depositos.extractos_cuentas_ahorros e
                ON e.id_cuenta_ahorro = v.id_cuenta_ahorro
               AND e.fecha_movimiento BETWEEN TO_DATE(:inicio,'YYYY-MM-DD')
                                          AND TO_DATE(:fin,'YYYY-MM-DD')

            LEFT JOIN depositos.tipo_movimiento tm 
                ON tm.codigo_movimiento = e.tipo_movimiento

            GROUP BY
                dp.id_datos_personal, dp.documento, nombre_completo,
                ingresos_mensuales, egresos_mensuales,
                z.nombre_zona, sz.nombre_sub_zona,
                v.nombre_agencia, v.saldo_actual_cuenta
        )

        SELECT
            *,
            CASE 
                WHEN total_consignaciones > ingresos_mensuales THEN 'INUSUAL'
                WHEN total_consignaciones > egresos_mensuales THEN 'INUSUAL'
                ELSE 'NORMAL'
            END AS estado_inusual,

            ROUND(
               (CASE WHEN ingresos_mensuales > 0\s
                     THEN (total_consignaciones / ingresos_mensuales) * 100\s
                     ELSE 0 END)::numeric
            , 2) AS pct_vs_ingresos,
            
            ROUND(
               (CASE WHEN egresos_mensuales > 0\s
                     THEN (total_consignaciones / egresos_mensuales) * 100\s
                     ELSE 0 END)::numeric
            , 2) AS pct_vs_egresos

        FROM movimientos
        ORDER BY total_consignaciones DESC
        """;

        List<Map<String, Object>> rows = jdbc.queryForList(sql, params);
        List<InformeMovimientosInusualesDTO> lista = new ArrayList<>();

        for (Map<String, Object> row : rows) {

            InformeMovimientosInusualesDTO dto = new InformeMovimientosInusualesDTO();

            dto.idDatosPersonal      = row.get("id_datos_personal") != null ? ((Number) row.get("id_datos_personal")).longValue() : null;
            dto.documento            = (String) row.get("documento");
            dto.nombreCompleto       = (String) row.get("nombre_completo");

            dto.ingresosMensuales    = row.get("ingresos_mensuales") != null ? ((Number) row.get("ingresos_mensuales")).doubleValue() : 0;
            dto.egresosMensuales     = row.get("egresos_mensuales") != null ? ((Number) row.get("egresos_mensuales")).doubleValue() : 0;

            dto.nombreZona           = (String) row.get("nombre_zona");
            dto.nombreSubZona        = (String) row.get("nombre_sub_zona");

            dto.nombreAgencia        = (String) row.get("nombre_agencia");
            dto.saldoAportes         = row.get("saldo_aportes") != null ? ((Number) row.get("saldo_aportes")).doubleValue() : 0;

            dto.totalConsignaciones  = row.get("total_consignaciones") != null ? ((Number) row.get("total_consignaciones")).doubleValue() : 0;

            dto.estadoInusual        = (String) row.get("estado_inusual");

            dto.pctVsIngresos        = row.get("pct_vs_ingresos") != null ? ((Number) row.get("pct_vs_ingresos")).doubleValue() : 0;
            dto.pctVsEgresos         = row.get("pct_vs_egresos") != null ? ((Number) row.get("pct_vs_egresos")).doubleValue() : 0;

            lista.add(dto);
        }

        return lista;
    }
}
