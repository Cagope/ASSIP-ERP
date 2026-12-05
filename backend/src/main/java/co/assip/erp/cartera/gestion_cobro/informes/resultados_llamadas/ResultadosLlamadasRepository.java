package co.assip.erp.cartera.gestion_cobro.informes.resultados_llamadas;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.*;
import co.assip.erp.cartera.gestion_cobro.informes.resultados_llamadas.dto.*;

@Repository
@RequiredArgsConstructor
public class ResultadosLlamadasRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias() {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias ORDER BY codigo_agencia", Map.of());
    }

    public Map<String, List<Map<String, Object>>> filtros(List<Integer> agencias) {
        return Map.of("resultados", jdbc.queryForList("""
            SELECT codigo, descripcion FROM cartera.resultados_gestion_cobro
            UNION ALL SELECT 'SIN_RESULTADO', 'SIN RESULTADO REGISTRADO'
            ORDER BY codigo
            """, Map.of()), "funcionarios", jdbc.queryForList("""
            SELECT DISTINCT u.id_usuario, u.username, u.nombre_completo
            FROM seguridad.usuarios u
            JOIN cartera.gestiones_cobro g ON g.fk_seguridad_creacion = u.id_usuario
            JOIN cartera.carteras_creditos c ON c.id_cartera_credito = g.id_cartera_credito
            JOIN cartera.tipos_gestion_cobro t ON t.id_tipo_gestion_cobro = g.id_tipo_gestion_cobro
            WHERE c.id_agencia IN (:agencias) AND t.codigo = '01'
            ORDER BY u.nombre_completo
            """, Map.of("agencias", agencias)));
    }

    // La ventana de recaudo se calcula antes de aplicar los filtros del informe.
    public List<Map<String, Object>> consultar(ResultadosLlamadasFiltroDTO f, List<Integer> agencias) {
        var p = new MapSqlParameterSource().addValue("agencias", agencias)
            .addValue("desde", f.desde()).addValue("hasta", f.hasta());
        StringBuilder sql = new StringBuilder("""
            WITH llamadas AS (
                SELECT g.*, c.pagare_cartera AS pagare, c.codigo_estado_cartera,
                    a.codigo_agencia, a.nombre_agencia, d.documento,
                    trim(concat_ws(' ', d.primer_apellido, d.segundo_apellido, d.nombres)) AS nombre_persona,
                    u.nombre_completo AS funcionario, u.username AS usuario,
                    COALESCE(r.codigo, 'SIN_RESULTADO') AS codigo_resultado,
                    COALESCE(r.descripcion, 'SIN RESULTADO REGISTRADO') AS resultado,
                    COALESCE(r.contacto_efectivo, false) AS contacto_efectivo,
                    row_number() OVER (PARTITION BY g.id_cartera_credito, g.id_datos_personal, g.tipo_deudor
                        ORDER BY g.fecha_gestion DESC, g.hora_gestion DESC NULLS LAST, g.id_gestion_cobro DESC) AS orden
                FROM cartera.gestiones_cobro g
                JOIN cartera.tipos_gestion_cobro t ON t.id_tipo_gestion_cobro = g.id_tipo_gestion_cobro
                JOIN cartera.carteras_creditos c ON c.id_cartera_credito = g.id_cartera_credito
                JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
                JOIN hoja_vida.datos_personales d ON d.id_datos_personal = g.id_datos_personal
                LEFT JOIN seguridad.usuarios u ON u.id_usuario = g.fk_seguridad_creacion
                LEFT JOIN cartera.resultados_gestion_cobro r ON r.id_resultado_gestion_cobro = g.id_resultado_gestion_cobro
                WHERE t.codigo = '01' AND c.id_agencia IN (:agencias) AND g.fecha_gestion <= :hasta
            ), promesas AS (
                SELECT p.id_gestion_cobro_compromiso, p.id_gestion_cobro, g.id_cartera_credito,
                    p.fecha_compromiso, p.valor_compromiso,
                    g.fecha_gestion + COALESCE(g.hora_gestion, TIME '00:00:00') AS inicio,
                    lead(g.fecha_gestion + COALESCE(g.hora_gestion, TIME '00:00:00')) OVER (
                        PARTITION BY g.id_cartera_credito ORDER BY g.fecha_gestion, g.hora_gestion NULLS FIRST,
                        p.id_gestion_cobro_compromiso) AS siguiente
                FROM cartera.gestiones_cobro_compromisos p
                JOIN cartera.gestiones_cobro g ON g.id_gestion_cobro = p.id_gestion_cobro
                JOIN cartera.carteras_creditos c ON c.id_cartera_credito = g.id_cartera_credito
                WHERE c.id_agencia IN (:agencias) AND g.fecha_gestion <= :hasta
            ), recaudos AS (
                SELECT p.*, COALESCE(x.total, 0) AS total_pagado, COALESCE(x.en_plazo, 0) AS pagado_en_plazo,
                    x.cantidad AS cantidad_pagos
                FROM promesas p
                LEFT JOIN LATERAL (
                    SELECT sum(v.valor) AS total,
                        sum(v.valor) FILTER (WHERE e.hora < p.fecha_compromiso + INTERVAL '1 day') AS en_plazo,
                        count(*) AS cantidad
                    FROM cartera.extractos_cartera e
                    CROSS JOIN LATERAL (SELECT COALESCE(e.pago_efectivo,0) + COALESCE(e.pago_cheques,0)
                        + COALESCE(e.pago_notas,0) + COALESCE(e.pago_consignacion,0)
                        + COALESCE(e.pago_pse,0) + COALESCE(e.otro_pago,0) AS valor) v
                    WHERE e.id_cartera_credito = p.id_cartera_credito AND e.estado = 'A'
                        AND e.tipo_comprobante IN ('XX','CC') AND e.fecha_pago <= :hasta
                        AND e.hora >= p.inicio AND (p.siguiente IS NULL OR e.hora < p.siguiente)
                        AND v.valor > 0
                ) x ON true
            ), evaluacion AS (
                SELECT r.*, greatest(valor_compromiso - total_pagado, 0) AS valor_pendiente,
                    CASE WHEN pagado_en_plazo >= valor_compromiso THEN 'CUMPLIDO'
                         WHEN total_pagado >= valor_compromiso THEN 'CUMPLIDO FUERA DE PLAZO'
                         WHEN siguiente IS NOT NULL AND siguiente::date <= fecha_compromiso THEN 'REPROGRAMADO'
                         WHEN :hasta <= fecha_compromiso THEN 'PENDIENTE DE VENCIMIENTO'
                         WHEN total_pagado > 0 THEN 'CUMPLIDO PARCIALMENTE'
                         ELSE 'INCUMPLIDO' END AS estado_compromiso
                FROM recaudos r
            )
            SELECT l.id_gestion_cobro AS control_gestion, l.id_cartera_credito AS control_credito,
                l.id_datos_personal AS control_persona, l.fk_seguridad_creacion AS control_usuario,
                l.codigo_agencia, l.nombre_agencia, l.pagare, l.documento, l.nombre_persona,
                l.tipo_deudor, l.fecha_gestion, l.hora_gestion, l.telefono_contactado,
                l.nombre_persona_contactada, l.codigo_resultado, l.resultado, l.contacto_efectivo,
                l.funcionario, l.usuario, l.dias_mora, l.comentario_1 AS observacion,
                l.comentario_2 AS observacion_adicional, l.fecha_proximo_contacto,
                e.id_gestion_cobro_compromiso AS control_compromiso, e.fecha_compromiso,
                e.valor_compromiso, e.total_pagado, e.pagado_en_plazo, e.valor_pendiente,
                e.cantidad_pagos, e.estado_compromiso,
                CASE WHEN l.codigo_estado_cartera <> 'A' OR l.orden <> 1 THEN NULL
                     WHEN e.siguiente IS NULL AND e.estado_compromiso IN ('INCUMPLIDO','CUMPLIDO PARCIALMENTE') THEN e.fecha_compromiso + 1
                     WHEN l.codigo_resultado = '02' THEN l.fecha_gestion + 3
                     WHEN l.codigo_resultado = '03' THEN l.fecha_gestion + 1
                     WHEN l.codigo_resultado = '06' THEN l.fecha_proximo_contacto
                     WHEN l.codigo_resultado IN ('04','05','07','08','99') THEN l.fecha_gestion
                     ELSE NULL END AS fecha_seguimiento
            FROM llamadas l LEFT JOIN evaluacion e ON e.id_gestion_cobro = l.id_gestion_cobro
            WHERE l.fecha_gestion >= :desde
            """);
        if (f.resultado() != null && !f.resultado().isBlank()) {
            sql.append(" AND l.codigo_resultado = :resultado");
            p.addValue("resultado", f.resultado());
        }
        if (f.tipoDeudor() != null && !f.tipoDeudor().isBlank()) {
            sql.append(" AND l.tipo_deudor = :deudor");
            p.addValue("deudor", f.tipoDeudor());
        }
        if (f.idFuncionario() != null) {
            sql.append(" AND l.fk_seguridad_creacion = :funcionario");
            p.addValue("funcionario", f.idFuncionario());
        }
        sql.append(" ORDER BY l.fecha_gestion DESC, l.hora_gestion DESC NULLS LAST, l.id_gestion_cobro DESC");
        return jdbc.queryForList(sql.toString(), p);
    }
}
