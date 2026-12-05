package co.assip.erp.cartera.gestion_cobro.informes.historial;

import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;
import co.assip.erp.cartera.gestion_cobro.informes.historial.dto.GestionesHistorialFiltroDTO;

@Repository
@RequiredArgsConstructor
public class GestionesHistorialRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias() {
        return jdbc.queryForList("""
            SELECT id_agencia, codigo_agencia, nombre_agencia
            FROM general.datos_agencias ORDER BY codigo_agencia
            """, Map.of());
    }

    public List<Map<String, Object>> detalle(GestionesHistorialFiltroDTO f,
                                             List<Integer> agencias) {
        if (agencias.isEmpty()) return List.of();
        var p = new MapSqlParameterSource()
                .addValue("desde", f.desde()).addValue("hasta", f.hasta())
                .addValue("agencias", agencias);
        StringBuilder sql = new StringBuilder("""
            SELECT ag.codigo_agencia, ag.nombre_agencia,
                lc.codigo_linea_credito, lc.nombre_linea_credito,
                cc.pagare_cartera AS pagare,
                pt.documento AS documento_titular,
                trim(concat_ws(' ', pt.primer_apellido, pt.segundo_apellido, pt.nombres)) AS nombre_titular,
                pg.documento AS documento_gestionado,
                trim(concat_ws(' ', pg.primer_apellido, pg.segundo_apellido, pg.nombres)) AS nombre_gestionado,
                CASE gc.tipo_deudor WHEN 'P' THEN 'TITULAR' WHEN 'C' THEN 'CODEUDOR' ELSE gc.tipo_deudor END AS tipo_deudor,
                gc.fecha_gestion, gc.hora_gestion, cc.codigo_estado_cartera,
                gc.id_gestion_cobro AS control_gestion,
                tg.codigo AS codigo_gestion, tg.descripcion AS tipo_gestion,
                rg.descripcion AS resultado_gestion,
                gc.dias_mora, gc.saldo_inicial, gc.saldo_actual,
                gc.capital AS capital_vencido, gc.interes AS intereses_corrientes,
                gc.interes_mora AS intereses_moratorios,
                gc.telefono_contactado, gc.nombre_persona_contactada,
                gc.comentario_1 AS observacion, gc.comentario_2 AS observacion_adicional,
                gc.fecha_proximo_contacto,
                CASE WHEN ab.id_abogado IS NOT NULL THEN
                    trim(concat_ws(' ', pa.primer_apellido, pa.segundo_apellido, pa.nombres)) END AS nombre_abogado,
                us.username AS usuario, us.nombre_completo AS funcionario,
                gc.id_cartera_credito AS control_credito,
                gc.id_datos_personal AS control_persona,
                gc.fk_seguridad_creacion AS control_usuario
            FROM cartera.gestiones_cobro gc
            JOIN cartera.carteras_creditos cc ON cc.id_cartera_credito = gc.id_cartera_credito
            JOIN general.datos_agencias ag ON ag.id_agencia = cc.id_agencia
            JOIN cartera.lineas_creditos lc ON lc.id_linea_credito = cc.id_linea_credito
            JOIN hoja_vida.datos_personales pt ON pt.id_datos_personal = cc.id_datos_personal
            JOIN hoja_vida.datos_personales pg ON pg.id_datos_personal = gc.id_datos_personal
            JOIN cartera.tipos_gestion_cobro tg ON tg.id_tipo_gestion_cobro = gc.id_tipo_gestion_cobro
            JOIN seguridad.usuarios us ON us.id_usuario = gc.fk_seguridad_creacion
            LEFT JOIN cartera.resultados_gestion_cobro rg ON rg.id_resultado_gestion_cobro = gc.id_resultado_gestion_cobro
            LEFT JOIN cartera.abogados ab ON ab.id_abogado = gc.id_abogado
            LEFT JOIN hoja_vida.datos_personales pa ON pa.id_datos_personal = ab.id_datos_personal
            WHERE cc.id_agencia IN (:agencias)
            """);
        if (f.desde() != null) sql.append(" AND gc.fecha_gestion >= :desde");
        if (f.hasta() != null) sql.append(" AND gc.fecha_gestion <= :hasta");
        sql.append("CEDULA".equals(f.modalidad())
                ? " AND pg.documento = :valor" : " AND cc.pagare_cartera = :valor");
        p.addValue("valor", f.valor().trim());
        if (f.tipoGestion() != null && !f.tipoGestion().isBlank()) {
            sql.append(" AND tg.codigo = :tipoGestion");
            p.addValue("tipoGestion", f.tipoGestion());
        }
        if (f.tipoDeudor() != null && !f.tipoDeudor().isBlank()) {
            sql.append(" AND gc.tipo_deudor = :tipoDeudor");
            p.addValue("tipoDeudor", f.tipoDeudor());
        }
        if (f.idFuncionario() != null) {
            sql.append(" AND gc.fk_seguridad_creacion = :funcionario");
            p.addValue("funcionario", f.idFuncionario());
        }
        if (f.idAbogado() != null) {
            sql.append(" AND gc.id_abogado = :abogado");
            p.addValue("abogado", f.idAbogado());
        }
        sql.append(" ORDER BY gc.fecha_gestion DESC, gc.hora_gestion DESC NULLS LAST, "
                + "ag.codigo_agencia, cc.pagare_cartera, gc.id_gestion_cobro DESC");
        return jdbc.queryForList(sql.toString(), p);
    }

    public List<Map<String, Object>> compromisos(List<?> ids) {
        if (ids.isEmpty()) return List.of();
        return jdbc.queryForList("""
            SELECT cp.id_gestion_cobro AS control_gestion,
                cp.fecha_compromiso, cp.valor_compromiso, cp.cumplido,
                cp.fecha_cumplimiento, cp.observaciones
            FROM cartera.gestiones_cobro_compromisos cp
            WHERE cp.id_gestion_cobro IN (:ids)
            ORDER BY cp.fecha_compromiso
            """, Map.of("ids", ids));
    }

    public Map<String, List<Map<String, Object>>> filtros(List<Integer> agencias) {
        if (agencias.isEmpty()) return Map.of("tipos", List.of(), "funcionarios", List.of(), "abogados", List.of());
        var p = Map.of("agencias", agencias);
        return Map.of(
            "tipos", jdbc.queryForList("""
                SELECT codigo, descripcion FROM cartera.tipos_gestion_cobro ORDER BY codigo
                """, Map.of()),
            "funcionarios", jdbc.queryForList("""
                SELECT DISTINCT u.id_usuario, u.username, u.nombre_completo
                FROM seguridad.usuarios u JOIN cartera.gestiones_cobro g ON g.fk_seguridad_creacion = u.id_usuario
                JOIN cartera.carteras_creditos c ON c.id_cartera_credito = g.id_cartera_credito
                WHERE c.id_agencia IN (:agencias) ORDER BY u.nombre_completo
                """, p),
            "abogados", jdbc.queryForList("""
                SELECT DISTINCT a.id_abogado,
                    trim(concat_ws(' ', d.primer_apellido, d.segundo_apellido, d.nombres)) AS nombre
                FROM cartera.abogados a JOIN hoja_vida.datos_personales d ON d.id_datos_personal = a.id_datos_personal
                JOIN cartera.gestiones_cobro g ON g.id_abogado = a.id_abogado
                JOIN cartera.carteras_creditos c ON c.id_cartera_credito = g.id_cartera_credito
                WHERE c.id_agencia IN (:agencias) ORDER BY nombre
                """, p));
    }
}
