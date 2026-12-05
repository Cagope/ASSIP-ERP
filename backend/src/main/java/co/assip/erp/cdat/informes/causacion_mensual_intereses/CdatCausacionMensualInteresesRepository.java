package co.assip.erp.cdat.informes.causacion_mensual_intereses;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.util.*;
@Repository
@RequiredArgsConstructor
public class CdatCausacionMensualInteresesRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<Map<String,Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias WHERE id_agencia IN (:ids) ORDER BY codigo_agencia", Map.of("ids",ids));
    }
    public List<Map<String,Object>> periodos(List<Integer> ids) {
        return jdbc.queryForList("SELECT DISTINCT anio, mes FROM cdat.causaciones_mensuales_intereses WHERE id_agencia IN (:ids) AND estado='GENERADO' ORDER BY anio DESC, mes DESC", Map.of("ids",ids));
    }
    public List<Map<String, Object>> cobertura(List<Integer> ids, int anio, int mes) {
        return jdbc.queryForList("""
            SELECT a.codigo_agencia, a.nombre_agencia,
                   EXISTS (SELECT 1 FROM cdat.causaciones_mensuales_intereses c
                           WHERE c.id_agencia = a.id_agencia AND c.anio = :anio
                             AND c.mes = :mes AND c.estado = 'GENERADO') AS generado
            FROM general.datos_agencias a
            WHERE a.id_agencia IN (:ids)
            ORDER BY a.codigo_agencia
            """, Map.of("ids", ids, "anio", anio, "mes", mes));
    }

    public List<Map<String,Object>> detalle(List<Integer> ids, int anio, int mes) {
        return jdbc.queryForList("""
            SELECT a.codigo_agencia, d.codigo_cdat, d.documento, d.nombre_completo,
                   d.saldo_base, d.tasa_nominal_anual, d.dias_causados,
                   d.valor_interes, d.valor_retencion, d.valor_neto
            FROM cdat.causaciones_mensuales_intereses c
            JOIN cdat.causaciones_mensuales_intereses_detalle d
              ON d.id_causacion_mensual_interes=c.id_causacion_mensual_interes
            JOIN general.datos_agencias a ON a.id_agencia=c.id_agencia
            WHERE c.id_agencia IN (:ids) AND c.anio=:anio AND c.mes=:mes
              AND c.estado='GENERADO'
            ORDER BY a.codigo_agencia,d.codigo_cdat,d.id_causacion_mensual_interes_detalle
            """, Map.of("ids",ids,"anio",anio,"mes",mes));
    }
}
