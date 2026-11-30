package co.assip.erp.sarlaft.asesores.datos_asociados;

import lombok.RequiredArgsConstructor;
import co.assip.erp.sarlaft.asesores.datos_asociados.dto.DatosAsociadosDTO;
import co.assip.erp.sarlaft.asesores.datos_asociados.dto.AgenciaAsesoresDTO;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class DatosAsociadosRepository {
    private final JdbcTemplate jdbc;

    public List<AgenciaAsesoresDTO> agenciasAutorizadas(List<Integer> agencias) {
        if (agencias == null || agencias.isEmpty()) return List.of();
        String sql = """
                SELECT id_agencia, codigo_agencia, nombre_agencia
                FROM general.datos_agencias
                WHERE id_agencia = ANY (?::integer[])
                ORDER BY codigo_agencia
                """;
        return jdbc.query(con -> {
            var ps = con.prepareStatement(sql);
            ps.setArray(1, con.createArrayOf("integer", agencias.toArray(new Integer[0])));
            return ps;
        }, (rs, rowNum) -> new AgenciaAsesoresDTO(
                rs.getInt("id_agencia"), rs.getString("codigo_agencia"), rs.getString("nombre_agencia")));
    }

    /** Resumen derivado de la misma selección utilizada por el Excel. */
    public ResumenGenero contarPorGenero(LocalDate fecha, List<Integer> agencias) {
        List<DatosAsociadosDTO> asociados = consultar(fecha, agencias);
        long hombres = asociados.stream().filter(a -> "M".equals(a.generoResumen())).count();
        long mujeres = asociados.stream().filter(a -> "F".equals(a.generoResumen())).count();
        long total = asociados.size();
        return new ResumenGenero(total, hombres, mujeres, total - hombres - mujeres);
    }

    public record ResumenGenero(long total, long hombres, long mujeres, long sinClasificar) {}

    public List<DatosAsociadosDTO> consultar(LocalDate fecha, List<Integer> agencias) {
        if (agencias == null || agencias.isEmpty()) {
            throw new SecurityException("No existen agencias autorizadas para la consulta.");
        }
        String sql = """
            WITH saldos_cuenta AS (
                SELECT c.id_cuenta_ahorro, c.id_datos_personal, c.id_agencia,
                       c.fecha_apertura_cuenta,
                       COALESCE(SUM(e.valor_credito), 0) - COALESCE(SUM(e.valor_debito), 0) AS saldo
                FROM depositos.cuentas_ahorro c
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = c.id_forma_ahorro
                LEFT JOIN depositos.extractos_cuentas_ahorros e
                       ON e.id_cuenta_ahorro = c.id_cuenta_ahorro
                      AND e.fecha_movimiento < (?::date + INTERVAL '1 day')
                WHERE TRIM(f.codigo_forma) = '01' AND c.id_agencia = ANY (?::integer[])
                  AND c.fecha_apertura_cuenta <= ?::date
                GROUP BY c.id_cuenta_ahorro, c.id_datos_personal, c.id_agencia, c.fecha_apertura_cuenta
            ), personas AS (
                SELECT id_datos_personal, SUM(saldo) AS saldo,
                       MIN(fecha_apertura_cuenta) AS fecha_apertura,
                       (ARRAY_AGG(id_agencia ORDER BY fecha_apertura_cuenta, id_agencia))[1] AS id_agencia
                FROM saldos_cuenta
                GROUP BY id_datos_personal
                HAVING SUM(saldo) > 0
            ), hv AS (
                SELECT DISTINCT ON (id_datos_personal) *
                FROM reporting.vw_hoja_vida_general_total_reciente
                ORDER BY id_datos_personal
            )
            SELECT h.documento, h.primer_apellido, h.segundo_apellido, h.nombres,
                   h.nombre_genero, h.codigo_genero,
                   h.tipo_persona, a.nombre_agencia,
                   CASE WHEN h.fecha_nacimiento IS NOT NULL AND h.fecha_nacimiento <= ?::date
                        THEN EXTRACT(YEAR FROM AGE(?::date, h.fecha_nacimiento))::integer
                        ELSE NULL END AS edad,
                   h.asociado_peps, h.nombre_ocupacion, h.valor_salario,
                   (COALESCE(h.valor_pension,0) + COALESCE(h.ingresos_arriendo,0)
                    + COALESCE(h.ingresos_comisiones,0) + COALESCE(h.otros_ingresos,0)) AS otros_ingresos_total,
                   (COALESCE(h.egresos_familiares,0) + COALESCE(h.egresos_arriendo,0)
                    + COALESCE(h.egresos_credito,0) + COALESCE(h.otros_egresos,0)) AS egresos_total,
                   h.total_activos, h.total_pasivos, h.nombre_tipo_vivienda,
                   h.nombre_zona, h.direccion_residencia, h.ciudad_residencia,
                   h.estrato_social, h.nombre_escolaridad, h.nombre_estado_civil,
                   h.nombre_actividad_dian, h.cabeza_familia,
                   p.fecha_apertura, h.fecha_actualizacion
            FROM personas p
            JOIN hv h ON h.id_datos_personal = p.id_datos_personal
            LEFT JOIN general.datos_agencias a ON a.id_agencia = p.id_agencia
            ORDER BY h.documento
            """;
        return jdbc.query(con -> {
            var ps = con.prepareStatement(sql);
            ps.setObject(1, fecha);
            ps.setArray(2, con.createArrayOf("integer", agencias.toArray(new Integer[0])));
            ps.setObject(3, fecha);
            ps.setObject(4, fecha);
            ps.setObject(5, fecha);
            return ps;
        }, (rs, i) -> new DatosAsociadosDTO(rs));
    }

}
