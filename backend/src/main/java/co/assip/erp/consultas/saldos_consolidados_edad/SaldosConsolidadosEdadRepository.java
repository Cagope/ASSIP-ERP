package co.assip.erp.consultas.saldos_consolidados_edad;

import co.assip.erp.consultas.saldos_consolidados_edad.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.time.LocalDate;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class SaldosConsolidadosEdadRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public record Agencia(Integer idAgencia, String codigoAgencia, String nombreAgencia) {}

    public List<Agencia> agencias(List<Integer> ids) {
        return jdbc.query("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias WHERE id_agencia IN (:ids) ORDER BY codigo_agencia", Map.of("ids", ids),
            (r,n) -> new Agencia(r.getInt(1), r.getString(2).trim(), r.getString(3)));
    }

    public boolean cerrado(LocalDate corte, List<Integer> ids) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS (SELECT 1 FROM depositos.cierres_mensuales WHERE fecha_cierre=:corte AND estado_cierre='C')
               AND EXISTS (SELECT 1 FROM cartera.cierres_cartera WHERE fecha_corte=:corte AND estado_cierre='C')
               AND (SELECT COUNT(DISTINCT id_agencia) FROM cdat.cierres_mensuales_cdats
                    WHERE fecha_corte=:corte AND estado='GENERADO' AND id_agencia IN (:ids)) = :cantidad
            """, Map.of("corte", corte, "ids", ids, "cantidad", ids.size()), Boolean.class));
    }

    public record Forma(String codigo, String nombre) {}

    public List<Forma> formas(LocalDate corte, List<Integer> ids) {
        return jdbc.query("""
            SELECT TRIM(d.codigo_forma) codigo, MAX(d.nombre_forma) nombre
            FROM depositos.cierres_mensuales_detalle d
            JOIN depositos.cierres_mensuales c ON c.id_cierre_mensual=d.id_cierre_mensual
            WHERE c.fecha_cierre=:corte AND c.estado_cierre='C'
              AND d.id_agencia IN (:ids) AND TRIM(d.codigo_forma)<>'01'
            GROUP BY TRIM(d.codigo_forma)
            ORDER BY codigo
            """, Map.of("corte", corte, "ids", ids),
            (r,n) -> new Forma(r.getString(1), r.getString(2)));
    }

    public List<SaldosConsolidadosEdadDetalleDTO> consultar(LocalDate corte, List<Integer> ids) {
        return jdbc.query("""
            WITH formas AS (
                SELECT d.id_agencia, TRIM(d.documento) documento,
                    TRIM(d.codigo_forma) codigo, SUM(d.saldo_cierre) saldo
                FROM depositos.cierres_mensuales_detalle d
                JOIN depositos.cierres_mensuales c ON c.id_cierre_mensual=d.id_cierre_mensual
                WHERE c.fecha_cierre=:corte AND c.estado_cierre='C' AND d.id_agencia IN (:ids)
                GROUP BY d.id_agencia, TRIM(d.documento), TRIM(d.codigo_forma)
            ), depositos AS (
                SELECT d.id_agencia, d.documento,
                    SUM(CASE WHEN d.codigo='01' THEN d.saldo ELSE 0 END) aportes,
                    SUM(CASE WHEN d.codigo<>'01' THEN d.saldo ELSE 0 END) ahorros,
                    ARRAY_AGG(d.codigo ORDER BY d.codigo) FILTER (WHERE d.codigo<>'01') codigos,
                    ARRAY_AGG(d.saldo ORDER BY d.codigo) FILTER (WHERE d.codigo<>'01') saldos
                FROM formas d
                GROUP BY d.id_agencia, d.documento
                HAVING SUM(CASE WHEN d.codigo='01' THEN d.saldo ELSE 0 END)<>0
            ), cdats AS (
                SELECT d.id_agencia, TRIM(d.documento) documento, SUM(d.saldo_actual_cdat) saldo
                FROM cdat.cierres_mensuales_cdats_detalle d
                JOIN cdat.cierres_mensuales_cdats c ON c.id_cierre_mensual_cdat=d.id_cierre_mensual_cdat
                WHERE c.fecha_corte=:corte AND c.estado='GENERADO' AND d.estado_cdat='A'
                  AND d.id_agencia IN (:ids) AND c.id_agencia IN (:ids)
                GROUP BY d.id_agencia, TRIM(d.documento)
            ), cartera AS (
                SELECT d.id_agencia, TRIM(d.documento) documento, SUM(d.saldo_actual) saldo
                FROM cartera.cierres_cartera_creditos d
                JOIN cartera.cierres_cartera c ON c.id_cierre_cartera=d.id_cierre_cartera
                WHERE c.fecha_corte=:corte AND c.estado_cierre='C' AND d.codigo_estado_cartera='A'
                  AND d.id_agencia IN (:ids)
                GROUP BY d.id_agencia, TRIM(d.documento)
            ), personas AS (
                SELECT DISTINCT ON (TRIM(documento)) TRIM(documento) documento,
                    TRIM(CONCAT_WS(' ',primer_apellido,segundo_apellido,nombres)) nombre,
                    id_datos_personal,tipo_persona,fecha_nacimiento
                FROM hoja_vida.datos_personales
                ORDER BY TRIM(documento),fecha_actualizacion DESC NULLS LAST,id_datos_personal DESC
            )
            SELECT a.documento,p.nombre,p.tipo_persona,h.nombre_genero,p.fecha_nacimiento,
                EXTRACT(YEAR FROM AGE(CAST(:corte AS date),p.fecha_nacimiento))::integer edad,
                a.aportes,a.ahorros,COALESCE(cd.saldo,0),COALESCE(ca.saldo,0),
                a.id_agencia, TRIM(ag.codigo_agencia), ag.nombre_agencia,
                h.ciudad_residencia,h.direccion_residencia,h.telefono,h.celular_uno,h.correo_personal,a.codigos,a.saldos
            FROM depositos a
            JOIN general.datos_agencias ag ON ag.id_agencia=a.id_agencia
            LEFT JOIN personas p ON p.documento=a.documento
            LEFT JOIN LATERAL (
                SELECT nombre_genero,ciudad_residencia,direccion_residencia,telefono,celular_uno,correo_personal
                FROM reporting.vw_hoja_vida_general_total_reciente h
                WHERE h.id_datos_personal=p.id_datos_personal
                ORDER BY nombre_genero,ciudad_residencia,direccion_residencia,telefono,celular_uno,correo_personal
                LIMIT 1
            ) h ON TRUE
            LEFT JOIN cdats cd ON cd.documento=a.documento AND cd.id_agencia=a.id_agencia
            LEFT JOIN cartera ca ON ca.documento=a.documento AND ca.id_agencia=a.id_agencia
            ORDER BY ag.codigo_agencia, edad NULLS LAST,a.documento
            """, Map.of("corte", corte,"ids",ids), (r,n) -> new SaldosConsolidadosEdadDetalleDTO(
                r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getObject(5,LocalDate.class),
                r.getObject(6,Integer.class),r.getBigDecimal(7),r.getBigDecimal(8),r.getBigDecimal(9),r.getBigDecimal(10),
                r.getInt(11),r.getString(12),r.getString(13),r.getString(14),r.getString(15),
                r.getString(16),r.getString(17),r.getString(18), leerSaldos(r)));
    }
    private Map<String, java.math.BigDecimal> leerSaldos(java.sql.ResultSet r) throws java.sql.SQLException {
        Map<String, java.math.BigDecimal> resultado = new LinkedHashMap<>();
        var codigos = r.getArray(19);
        var saldos = r.getArray(20);
        if (codigos != null && saldos != null) {
            try {
                Object[] claves = (Object[]) codigos.getArray();
                Object[] valores = (Object[]) saldos.getArray();
                for (int i = 0; i < claves.length; i++) {
                    resultado.put(claves[i].toString(), (java.math.BigDecimal) valores[i]);
                }
            } finally {
                codigos.free();
                saldos.free();
            }
        }
        return resultado;
    }
}
