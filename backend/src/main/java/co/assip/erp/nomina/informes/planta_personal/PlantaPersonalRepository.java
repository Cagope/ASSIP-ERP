package co.assip.erp.nomina.informes.planta_personal;

import co.assip.erp.nomina.informes.planta_personal.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class PlantaPersonalRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("""
                SELECT id_agencia, codigo_agencia, nombre_agencia
                FROM general.datos_agencias
                WHERE id_agencia IN (:ids) AND codigo_agencia <> '00'
                ORDER BY codigo_agencia
                """, Map.of("ids", ids));
    }

    public Map<String, Object> filtros(List<Integer> ids) {
        return Map.of(
                "agencias", agencias(ids),
                "cargos", jdbc.queryForList("""
                        SELECT id_cargo AS "idCargo", nombre_cargo AS "nombreCargo"
                        FROM nomina.cargos ORDER BY nombre_cargo
                        """, Map.of()),
                "secciones", jdbc.queryForList("""
                        SELECT id_seccion AS "idSeccion", nombre_seccion AS "nombreSeccion"
                        FROM nomina.secciones_nomina ORDER BY nombre_seccion
                        """, Map.of()),
                "tipos", jdbc.queryForList("""
                        SELECT id_tipo_contrato AS "idTipoContrato", nombre
                        FROM nomina.tipos_contrato ORDER BY nombre
                        """, Map.of()));
    }

    public List<PlantaPersonalFilaDTO> consultar(List<Integer> ids,
            PlantaPersonalFiltrosDTO filtros, String estado, LocalDate corte) {
        // Un registro por contrato. Los empleados sin contrato también son visibles.
        var sql = new StringBuilder("""
                SELECT e.id_empleado, a.codigo_agencia AS agencia, dp.documento,
                       concat_ws(' ', dp.primer_apellido, dp.segundo_apellido, dp.nombres) AS nombre,
                       cg.nombre_cargo AS cargo, s.nombre_seccion AS seccion,
                       tc.nombre AS tipo_contrato, c.fecha_inicio, c.fecha_fin,
                       c.salario_base, c.periodo_pago,
                       CASE WHEN e.activo AND c.activo THEN 'ACTIVO'
                            WHEN c.id_contrato IS NULL THEN 'SIN CONTRATO'
                            ELSE 'INACTIVO' END AS estado
                FROM nomina.empleados e
                JOIN general.datos_agencias a ON a.id_agencia = e.id_agencia
                JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal = e.id_datos_personal
                LEFT JOIN nomina.empleado_contratos c ON c.id_empleado = e.id_empleado
                LEFT JOIN nomina.cargos cg ON cg.id_cargo = c.id_cargo
                LEFT JOIN nomina.secciones_nomina s ON s.id_seccion = c.id_seccion
                LEFT JOIN nomina.tipos_contrato tc ON tc.id_tipo_contrato = c.id_tipo_contrato
                WHERE e.id_agencia IN (:ids) AND a.codigo_agencia <> '00'
                """);
        var params = new MapSqlParameterSource("ids", ids);
        if (estado.equals("ACTIVOS")) {
            sql.append(" AND e.activo AND c.activo");
        } else if (estado.equals("INACTIVOS")) {
            sql.append(" AND (NOT e.activo OR c.activo = false)");
        }
        agregarFiltro(sql, params, "c.id_seccion", "seccion", filtros.idSeccion());
        agregarFiltro(sql, params, "c.id_cargo", "cargo", filtros.idCargo());
        agregarFiltro(sql, params, "c.id_tipo_contrato", "tipo", filtros.idTipoContrato());
        sql.append(" ORDER BY a.codigo_agencia, nombre, c.fecha_inicio DESC");
        return jdbc.query(sql.toString(), params, (rs, i) -> {
            LocalDate inicio = rs.getObject("fecha_inicio", LocalDate.class);
            LocalDate fin = rs.getObject("fecha_fin", LocalDate.class);
            LocalDate hasta = fin != null && fin.isBefore(corte) ? fin : corte;
            Long meses = inicio == null ? null : Math.max(0, ChronoUnit.MONTHS.between(inicio, hasta));
            return new PlantaPersonalFilaDTO(rs.getInt("id_empleado"),
                    rs.getString("agencia"), rs.getString("documento"), rs.getString("nombre"),
                    rs.getString("cargo"), rs.getString("seccion"), rs.getString("tipo_contrato"),
                    inicio, fin, meses, rs.getBigDecimal("salario_base"),
                    rs.getString("periodo_pago"), rs.getString("estado"));
        });
    }

    private void agregarFiltro(StringBuilder sql, MapSqlParameterSource params,
            String columna, String parametro, Integer valor) {
        if (valor != null && valor != 0) {
            sql.append(" AND ").append(columna).append(" = :").append(parametro);
            params.addValue(parametro, valor);
        }
    }
}
