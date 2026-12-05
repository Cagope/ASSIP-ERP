package co.assip.erp.cartera.gestion_cobro.informes.seguimiento_cartas;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.*;
import co.assip.erp.cartera.gestion_cobro.informes.seguimiento_cartas.dto.*;

@Repository
@RequiredArgsConstructor
public class SeguimientoCartasRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias() {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias ORDER BY codigo_agencia", Map.of());
    }

    public Map<String, List<Map<String, Object>>> filtros(List<Integer> agencias) {
        return Map.of("tipos", jdbc.queryForList("""
            SELECT codigo, descripcion FROM cartera.tipos_gestion_cobro
            WHERE codigo IN ('02','03','04','05') ORDER BY codigo
            """, Map.of()), "funcionarios", jdbc.queryForList("""
            SELECT DISTINCT u.id_usuario, u.username, u.nombre_completo
            FROM seguridad.usuarios u
            JOIN cartera.gestiones_cobro g ON g.fk_seguridad_creacion = u.id_usuario
            JOIN cartera.carteras_creditos c ON c.id_cartera_credito = g.id_cartera_credito
            JOIN cartera.tipos_gestion_cobro t ON t.id_tipo_gestion_cobro = g.id_tipo_gestion_cobro
            WHERE c.id_agencia IN (:agencias) AND t.codigo IN ('02','03','04','05')
            ORDER BY u.nombre_completo
            """, Map.of("agencias", agencias)));
    }

    public List<Map<String, Object>> consultar(SeguimientoCartasFiltroDTO f, List<Integer> agencias) {
        var p = new MapSqlParameterSource().addValue("agencias", agencias)
            .addValue("desde", f.desde()).addValue("hasta", f.hasta());
        var sql = new StringBuilder("""
            WITH cartas AS (
                SELECT g.*, t.codigo AS codigo_gestion, t.descripcion AS tipo_gestion,
                    row_number() OVER (PARTITION BY g.id_cartera_credito ORDER BY
                        g.fecha_gestion DESC, g.hora_gestion DESC NULLS LAST,
                        g.id_gestion_cobro DESC) AS orden
                FROM cartera.gestiones_cobro g
                JOIN cartera.tipos_gestion_cobro t ON t.id_tipo_gestion_cobro = g.id_tipo_gestion_cobro
                JOIN cartera.carteras_creditos c ON c.id_cartera_credito = g.id_cartera_credito
                WHERE t.codigo IN ('02','03','04','05') AND c.id_agencia IN (:agencias)
                    AND g.fecha_gestion <= CURRENT_DATE
            )
            SELECT g.id_gestion_cobro AS control_gestion, g.id_cartera_credito AS control_credito,
                g.id_datos_personal AS control_persona, g.fk_seguridad_creacion AS control_usuario,
                g.orden AS control_orden, a.codigo_agencia, a.nombre_agencia,
                c.pagare_cartera AS pagare, c.codigo_estado_cartera,
                d.documento, trim(concat_ws(' ', d.primer_apellido, d.segundo_apellido, d.nombres)) AS nombre_persona,
                g.tipo_deudor, g.fecha_gestion, g.hora_gestion, g.codigo_gestion, g.tipo_gestion,
                g.dias_mora AS mora_registrada, g.saldo_actual AS saldo_al_generar,
                v.saldo_actual, m.mora_actual, u.nombre_completo AS funcionario,
                g.comentario_1 AS observacion, r.descripcion AS etapa_actual,
                CASE WHEN c.codigo_estado_cartera <> 'A' THEN 'NO ACTIVO'
                    WHEN v.saldo_actual IS NULL OR m.mora_actual IS NULL THEN 'SIN INFORMACION'
                    WHEN m.mora_actual = 0 OR v.saldo_actual <= 0 THEN 'NORMALIZADO'
                    WHEN g.dias_mora IS NULL THEN 'SIN INFORMACION'
                    WHEN m.mora_actual < g.dias_mora THEN 'MEJORO'
                    WHEN m.mora_actual = g.dias_mora THEN 'MANTIENE MORA'
                    ELSE 'AUMENTO MORA' END AS estado_evolucion,
                CASE WHEN c.codigo_estado_cartera <> 'A' THEN 'NO ACTIVO'
                    WHEN EXISTS (SELECT 1 FROM cartera.gestiones_cobro x
                        JOIN cartera.tipos_gestion_cobro tx ON tx.id_tipo_gestion_cobro = x.id_tipo_gestion_cobro
                        WHERE x.id_cartera_credito = g.id_cartera_credito AND tx.codigo = '08'
                            AND x.fecha_gestion <= CURRENT_DATE) THEN 'REMITIDO A ABOGADO'
                    WHEN v.saldo_actual IS NULL OR m.mora_actual IS NULL THEN 'SIN INFORMACION'
                    WHEN m.mora_actual = 0 OR v.saldo_actual <= 0 THEN 'NORMALIZADO'
                    WHEN m.mora_actual BETWEEN 1 AND 14 THEN 'SEGUIMIENTO TELEFONICO'
                    WHEN r.codigo IS NULL THEN 'SIN REGLA PARAMETRIZADA'
                    WHEN r.codigo > g.codigo_gestion THEN 'AVANZAR ETAPA'
                    WHEN r.codigo = g.codigo_gestion THEN 'MANTIENE ETAPA'
                    ELSE 'DISMINUYO ETAPA DE MORA' END AS estado_seguimiento
            FROM cartas g
            JOIN cartera.carteras_creditos c ON c.id_cartera_credito = g.id_cartera_credito
            JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
            JOIN hoja_vida.datos_personales d ON d.id_datos_personal = g.id_datos_personal
            LEFT JOIN seguridad.usuarios u ON u.id_usuario = g.fk_seguridad_creacion
            LEFT JOIN cartera.vw_cartera_creditos_total v ON v.id_cartera_credito = g.id_cartera_credito
            CROSS JOIN LATERAL (SELECT CASE WHEN v.proxima_fecha_capital IS NULL AND v.proxima_fecha_interes IS NULL
                THEN NULL ELSE greatest(CURRENT_DATE - least(v.proxima_fecha_capital, v.proxima_fecha_interes), 0)
                END AS mora_actual) m
            LEFT JOIN LATERAL (
                SELECT t.codigo, t.descripcion FROM cartera.reglas_gestion_cobro rg
                JOIN cartera.tipos_gestion_cobro t ON t.id_tipo_gestion_cobro = rg.id_tipo_gestion_cobro
                WHERE rg.activo AND t.activo AND t.codigo IN ('02','03','04','05','06')
                    AND m.mora_actual BETWEEN rg.dias_mora_desde AND rg.dias_mora_hasta
                ORDER BY t.codigo DESC LIMIT 1
            ) r ON true
            WHERE g.fecha_gestion BETWEEN :desde AND :hasta
            """);
        if (f.tipoCarta() != null && !f.tipoCarta().isBlank()) {
            sql.append(" AND g.codigo_gestion = :tipo");
            p.addValue("tipo", f.tipoCarta());
        }
        if (f.tipoDeudor() != null && !f.tipoDeudor().isBlank()) {
            sql.append(" AND g.tipo_deudor = :deudor");
            p.addValue("deudor", f.tipoDeudor());
        }
        if (f.estadoCredito() != null && !f.estadoCredito().isBlank()) {
            sql.append(" AND c.codigo_estado_cartera = :estado");
            p.addValue("estado", f.estadoCredito());
        }
        if (f.idFuncionario() != null) {
            sql.append(" AND g.fk_seguridad_creacion = :funcionario");
            p.addValue("funcionario", f.idFuncionario());
        }
        sql.append(" ORDER BY g.fecha_gestion DESC, g.hora_gestion DESC NULLS LAST, g.id_gestion_cobro DESC");
        return jdbc.queryForList(sql.toString(), p);
    }
}
