package co.assip.erp.nomina.analisis.dashboard_nomina;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import co.assip.erp.nomina.analisis.dashboard_nomina.dto.AlertasNominaDTO.Alerta;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class DashboardNominaRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public record Fila(int empleado, boolean activo, Integer contrato,
            String agencia, String nombreAgencia, String seccion,
            String tipo, String cargo, BigDecimal salario) {}

    public List<Map<String, Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("""
                SELECT id_agencia, codigo_agencia, nombre_agencia
                FROM general.datos_agencias
                WHERE id_agencia IN (:ids) AND codigo_agencia <> '00'
                ORDER BY codigo_agencia
                """, Map.of("ids", ids));
    }

    // Una fila por contrato activo; conserva empleados sin contrato activo.
    public List<Fila> consultar(List<Integer> ids) {
        return jdbc.query("""
                SELECT e.id_empleado, e.activo, c.id_contrato,
                       a.codigo_agencia, a.nombre_agencia,
                       COALESCE(s.nombre_seccion, 'Sin sección') AS seccion,
                       COALESCE(t.nombre, 'Sin tipo') AS tipo,
                       COALESCE(cg.nombre_cargo, 'Sin cargo') AS cargo,
                       COALESCE(c.salario_base, 0) AS salario
                FROM nomina.empleados e
                JOIN general.datos_agencias a ON a.id_agencia = e.id_agencia
                LEFT JOIN nomina.empleado_contratos c
                    ON c.id_empleado = e.id_empleado AND c.activo AND e.activo
                LEFT JOIN nomina.secciones_nomina s ON s.id_seccion = c.id_seccion
                LEFT JOIN nomina.tipos_contrato t ON t.id_tipo_contrato = c.id_tipo_contrato
                LEFT JOIN nomina.cargos cg ON cg.id_cargo = c.id_cargo
                WHERE e.id_agencia IN (:ids) AND a.codigo_agencia <> '00'
                ORDER BY a.codigo_agencia, e.id_empleado, c.id_contrato
                """, Map.of("ids", ids), (rs, i) -> new Fila(
                rs.getInt("id_empleado"), rs.getBoolean("activo"),
                rs.getObject("id_contrato", Integer.class),
                rs.getString("codigo_agencia"), rs.getString("nombre_agencia"),
                rs.getString("seccion"), rs.getString("tipo"), rs.getString("cargo"),
                rs.getBigDecimal("salario")));
    }
    // Salario mínimo parametrizado para la fecha actual.
    public BigDecimal salarioMinimoVigente() {
        var valores = jdbc.queryForList("""
                SELECT smmlv FROM nomina.variables_vigencia
                WHERE activo AND CURRENT_DATE BETWEEN fecha_inicial AND fecha_final
                ORDER BY fecha_inicial DESC, id_variable DESC
                LIMIT 1
                """, Map.of(), BigDecimal.class);
        return valores.isEmpty() ? null : valores.get(0);
    }

    // Cada regla produce una alerta independiente; no modifica contratos.
    public List<Alerta> alertas(List<Integer> ids) {
        return jdbc.query("""
                SELECT a.codigo_agencia AS agencia, dp.documento,
                       concat_ws(' ', dp.primer_apellido, dp.segundo_apellido,
                                 dp.nombres) AS nombre,
                       COALESCE(cg.nombre_cargo, 'Sin cargo') AS cargo,
                       regla.codigo, regla.prioridad, regla.fecha,
                       regla.fecha - CURRENT_DATE AS dias, regla.observacion
                FROM nomina.empleados e
                JOIN general.datos_agencias a ON a.id_agencia = e.id_agencia
                JOIN hoja_vida.datos_personales dp
                    ON dp.id_datos_personal = e.id_datos_personal
                LEFT JOIN nomina.empleado_contratos c
                    ON c.id_empleado = e.id_empleado AND c.activo
                LEFT JOIN nomina.tipos_contrato t
                    ON t.id_tipo_contrato = c.id_tipo_contrato
                LEFT JOIN nomina.cargos cg ON cg.id_cargo = c.id_cargo
                CROSS JOIN LATERAL (VALUES
                    ('SIN_CONTRATO', 'ALTA', NULL::date,
                     'Empleado activo sin contrato activo', c.id_contrato IS NULL),
                    ('CONTRATO_VENCIDO', 'ALTA', c.fecha_fin,
                     'Contrato activo con fecha final vencida', c.fecha_fin < CURRENT_DATE),
                    ('PROXIMO_VENCIMIENTO', 'ALTA', c.fecha_fin,
                     'Terminación dentro de los próximos 30 días',
                     c.fecha_fin BETWEEN CURRENT_DATE AND CURRENT_DATE + 30),
                    ('FIJO_SIN_FECHA', 'MEDIA', NULL::date,
                     'Contrato fijo sin fecha final registrada',
                     c.id_tipo_contrato = 1 AND c.fecha_fin IS NULL),
                    ('AVISO_SIN_REGISTRO', 'MEDIA', c.fecha_fin,
                     'Verificar aviso de renovación: no hay fecha de envío registrada',
                     c.id_tipo_contrato = 1 AND c.fecha_fin IS NOT NULL
                     AND c.fecha_fin <= CURRENT_DATE + 30
                     AND c.fecha_envio_nota_renovacion IS NULL),
                    ('SIN_EPS', 'ALTA', NULL::date, 'EPS no asignada',
                     t.aplica_salud AND c.id_eps IS NULL),
                    ('SIN_AFP', 'ALTA', NULL::date, 'AFP no asignada',
                     t.aplica_pension AND c.id_afp IS NULL),
                    ('SIN_ARL', 'ALTA', NULL::date, 'ARL no asignada',
                     t.aplica_arl AND c.id_arl IS NULL),
                    ('SIN_CAJA', 'ALTA', NULL::date, 'Caja de compensación no asignada',
                     t.aplica_caja_compensacion AND c.id_caja_compensacion IS NULL),
                    ('SIN_CESANTIAS', 'ALTA', NULL::date, 'Fondo de cesantías no asignado',
                     t.aplica_cesantias AND c.id_cesantias IS NULL),
                    ('SIN_CUENTA', 'ALTA', NULL::date, 'Cuenta de nómina no asignada',
                     c.id_contrato IS NOT NULL AND c.id_cuenta_ahorro_nomina IS NULL)
                ) AS regla(codigo, prioridad, fecha, observacion, aplica)
                WHERE e.activo AND e.id_agencia IN (:ids)
                  AND a.codigo_agencia <> '00' AND regla.aplica
                ORDER BY regla.prioridad, a.codigo_agencia, nombre, regla.codigo
                """, Map.of("ids", ids), (rs, i) -> new Alerta(
                rs.getString("agencia"), rs.getString("documento"),
                rs.getString("nombre"), rs.getString("cargo"),
                rs.getString("codigo"), rs.getString("prioridad"),
                rs.getObject("fecha", java.time.LocalDate.class),
                rs.getObject("dias", Integer.class), rs.getString("observacion")));
    }
}
