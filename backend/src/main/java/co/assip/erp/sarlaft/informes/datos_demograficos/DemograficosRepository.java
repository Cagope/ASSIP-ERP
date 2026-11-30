package co.assip.erp.sarlaft.informes.demograficos;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Repository
public class DemograficosRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public DemograficosRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> informeDatosDemograficos(Map<String, Object> filtros) {

        // Fecha de corte (si no viene, hoy)
        String fechaCorte = filtros.get("fecha") == null
                ? LocalDate.now().toString()
                : filtros.get("fecha").toString().trim();
        if (fechaCorte.isEmpty()) {
            fechaCorte = LocalDate.now().toString();
        }
        LocalDate corte = LocalDate.parse(fechaCorte);
        if (corte.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de corte no puede ser futura.");
        }

        Map<String, Object> params = new HashMap<>();
        params.put("fecha", fechaCorte);

        String sql = """
        WITH cuentas_forma_01 AS (
            SELECT
                c.id_cuenta_ahorro,
                c.id_datos_personal,
                c.id_agencia,
                c.fecha_apertura_cuenta,
                COALESCE(SUM(e.valor_credito), 0)
                    - COALESCE(SUM(e.valor_debito), 0) AS saldo_corte
            FROM depositos.cuentas_ahorro c
            INNER JOIN depositos.formas_ahorro f
                ON f.id_forma_ahorro = c.id_forma_ahorro
            LEFT JOIN depositos.extractos_cuentas_ahorros e
                ON e.id_cuenta_ahorro = c.id_cuenta_ahorro
               AND e.fecha_movimiento <= CAST(:fecha AS date)
            WHERE f.codigo_forma = '01'
              AND c.fecha_apertura_cuenta <= CAST(:fecha AS date)
            GROUP BY c.id_cuenta_ahorro, c.id_datos_personal,
                     c.id_agencia, c.fecha_apertura_cuenta
        ),
        aportes AS (
            SELECT
                c.id_datos_personal,
                MIN(c.fecha_apertura_cuenta) AS fecha_apertura_cuenta,
                SUM(c.saldo_corte) AS saldo_aportes,
                STRING_AGG(DISTINCT a.nombre_agencia, ', ' ORDER BY a.nombre_agencia) AS nombre_agencia
            FROM cuentas_forma_01 c
            INNER JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
            GROUP BY c.id_datos_personal
            HAVING SUM(c.saldo_corte) > 0
        ),
        hv_unica AS (
            SELECT DISTINCT ON (id_datos_personal) *
            FROM reporting.vw_hoja_vida_general_total_reciente
            ORDER BY id_datos_personal
        )
        SELECT
            hv.tipo_documento,
            hv.documento,
            hv.nombres,
            hv.primer_apellido,
            hv.segundo_apellido,

            v.fecha_apertura_cuenta     AS fecha_apertura,

            hv.direccion_residencia     AS direccion,
            hv.barrio,
            hv.telefono,
            hv.celular_uno,
            hv.celular_dos,
            hv.correo_personal          AS email,
            hv.ciudad_residencia        AS municipio,

            hv.nombre_genero,
            hv.nombre_escolaridad,
            hv.estrato_social,

            (
              COALESCE(hv.valor_salario,0) +
              COALESCE(hv.ingresos_arriendo,0) +
              COALESCE(hv.ingresos_comisiones,0) +
              COALESCE(hv.otros_ingresos,0)
            ) AS nivel_ingresos,

            hv.fecha_nacimiento,
            hv.nombre_estado_civil,

            cony.nombre_datos_familiar      AS nombre_conyuge,
            cony.documento_datos_familiar   AS cedula_conyuge,

            hv.cabeza_familia,
            hv.nombre_ocupacion,
            hv.nombre_sector_economico,
            hv.numero_hijos,

            hv.valor_salario,
            (
              COALESCE(hv.valor_salario,0) +
              COALESCE(hv.ingresos_arriendo,0) +
              COALESCE(hv.ingresos_comisiones,0) +
              COALESCE(hv.otros_ingresos,0)
            ) AS valor_ingresos,

            hv.otros_ingresos,

            (
              COALESCE(hv.egresos_familiares,0) +
              COALESCE(hv.egresos_arriendo,0) +
              COALESCE(hv.egresos_credito,0) +
              COALESCE(hv.otros_egresos,0)
            ) AS egresos,

            hv.total_activos,
            hv.total_pasivos,
            (COALESCE(hv.total_activos,0) - COALESCE(hv.total_pasivos,0)) AS valor_patrimonio,

            hv.nombre_tipo_vivienda,

            rp.nombre_referencia_personal   AS nombre_arrendador,
            rp.celular_referencia_personal  AS telefono_arrendador,

            hv.barrio                       AS ubicacion_vivienda,
            hv.celular_uno                 AS celular,
            hv.fecha_documento,
            hv.fecha_actualizacion,
            hv.asociado_peps               AS peps,
            hv.fecha_inicial_peps          AS fecha_peps,
            hv.observaciones_peps          AS comentario_peps,

            hv.familia_peps,
            sar.cedula_familia_peps,
            sar.nombre_familia_peps,

            hv.recibe_llamadas,
            hv.recibe_msm,
            hv.recibe_redes_sociales,
            hv.recibe_emails,
            hv.recibe_cartas,

            hv.nombre_zona,
            hv.nombre_sub_zona,

            EXTRACT(YEAR FROM age(TO_DATE(:fecha,'YYYY-MM-DD'), hv.fecha_nacimiento))::int AS edad,
            EXTRACT(YEAR FROM age(TO_DATE(:fecha,'YYYY-MM-DD'), v.fecha_apertura_cuenta))::int AS antiguedad,

            v.nombre_agencia               AS agencia,
            v.saldo_aportes AS saldo_aportes

        FROM hv_unica hv

        INNER JOIN aportes v
          ON v.id_datos_personal = hv.id_datos_personal

        LEFT JOIN hoja_vida.datos_familiares cony
          ON cony.id_datos_personal = hv.id_datos_personal
         AND cony.codigo_parentesco = '2'

        LEFT JOIN LATERAL (
            SELECT nombre_referencia_personal, celular_referencia_personal
            FROM hoja_vida.referencias_personales r
            WHERE r.id_datos_personal = hv.id_datos_personal
            LIMIT 1
        ) rp ON TRUE

        LEFT JOIN LATERAL (
            SELECT cedula_familia_peps, nombre_familia_peps
            FROM reporting.vw_hoja_vida_sarlaft_total r
            WHERE r.id_datos_personal = hv.id_datos_personal
            LIMIT 1
        ) sar ON TRUE

        
    """;

        return jdbc.queryForList(sql, params);
    }

}
