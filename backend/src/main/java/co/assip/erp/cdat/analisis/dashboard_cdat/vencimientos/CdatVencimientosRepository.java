package co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos;

import co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos.dto.CdatVencimientosResponseDTO.Certificado;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CdatVencimientosRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public String nombreAgencia(int id) {
        return jdbc.queryForObject("""
                SELECT codigo_agencia || ' - ' || nombre_agencia
                FROM general.datos_agencias WHERE id_agencia = :id
                """, new MapSqlParameterSource("id", id), String.class);
    }

    // Un cierre debe existir para cada agencia seleccionada, sin duplicados.
    public boolean cierreCompleto(LocalDate fecha, List<Integer> agencias) {
        Integer cantidad = jdbc.queryForObject("""
                SELECT COUNT(*) FROM (
                    SELECT id_agencia FROM cdat.cierres_mensuales_cdats
                    WHERE fecha_corte = :fecha AND estado = 'GENERADO'
                      AND id_agencia IN (:agencias)
                    GROUP BY id_agencia HAVING COUNT(*) = 1
                ) x
                """, parametros(fecha, agencias), Integer.class);
        return cantidad != null && cantidad == agencias.size();
    }

    public List<Certificado> certificados(LocalDate fecha, List<Integer> agencias, boolean actual) {
        String sql = actual ? """
                SELECT d.codigo_cdat, a.nombre_agencia, d.id_datos_personal,
                       v.documento, COALESCE(v.nombre_completo_apellidos, v.nombre_completo_nombres, '') AS nombre_completo,
                       d.fecha_vencimiento_cdat, d.saldo_actual_cdat
                FROM cdat.cuentas_cdats d
                JOIN general.datos_agencias a ON a.id_agencia = d.id_agencia
                LEFT JOIN cdat.vw_cdat_cuentas_total_extendida v ON v.id_cuenta_cdat = d.id_cuenta_cdat
                WHERE d.estado_cdat = 'A' AND d.id_agencia IN (:agencias)
                  AND d.saldo_actual_cdat > 0
                """ : """
                SELECT d.codigo_cdat, a.nombre_agencia, d.id_datos_personal,
                       d.documento, d.nombre_completo, d.fecha_vencimiento_cdat, d.saldo_actual_cdat
                FROM cdat.cierres_mensuales_cdats c
                JOIN cdat.cierres_mensuales_cdats_detalle d
                  ON d.id_cierre_mensual_cdat = c.id_cierre_mensual_cdat AND d.id_agencia = c.id_agencia
                JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
                WHERE c.estado = 'GENERADO' AND c.fecha_corte = :fecha
                  AND c.id_agencia IN (:agencias) AND d.estado_cdat = 'A' AND d.saldo_actual_cdat > 0
                """;
        return jdbc.query(sql, parametros(fecha, agencias), (rs, n) -> {
            LocalDate vencimiento = rs.getObject("fecha_vencimiento_cdat", LocalDate.class);
            return new Certificado(rs.getString("codigo_cdat"), rs.getString("nombre_agencia"),
                    rs.getObject("id_datos_personal", Integer.class), rs.getString("documento"),
                    rs.getString("nombre_completo"), vencimiento,
                    vencimiento == null ? null : java.time.temporal.ChronoUnit.DAYS.between(fecha, vencimiento),
                    rs.getBigDecimal("saldo_actual_cdat"));
        });
    }

    private MapSqlParameterSource parametros(LocalDate fecha, List<Integer> agencias) {
        return new MapSqlParameterSource("fecha", fecha).addValue("agencias", agencias);
    }
}
