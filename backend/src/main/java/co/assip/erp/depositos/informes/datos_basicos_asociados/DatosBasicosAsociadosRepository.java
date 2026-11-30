package co.assip.erp.depositos.informes.datos_basicos_asociados;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.*;
@Repository
public class DatosBasicosAsociadosRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public DatosBasicosAsociadosRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }
    public List<Map<String, Object>> listarFormasAhorro(List<Integer> agencias) {
        if (agencias.isEmpty()) {
            return List.of();
        }
        String sql = """
            SELECT id_agencia AS "idAgencia",
                   LPAD(TRIM(codigo_forma), 2, '0') AS "codigoForma",
                   nombre_forma AS "nombreForma"
            FROM depositos.formas_ahorro
            WHERE id_agencia IN (:agencias)
            ORDER BY codigo_forma, id_agencia
            """;
        return jdbc.queryForList(sql, Map.of("agencias", agencias));
    }

    public List<Map<String,Object>> consultar(String fechaCorte, String agencia, String codigoForma, String tipoPersona, List<Integer> agencias) {
        String sql = """
            WITH mov AS (
                SELECT
                    e.id_cuenta_ahorro,
                    COALESCE(SUM(e.valor_debito), 0) AS total_debitos,
                    COALESCE(SUM(e.valor_credito), 0) AS total_creditos,
                    MAX(e.fecha_movimiento) AS fecha_ultimo_movimiento
                FROM depositos.extractos_cuentas_ahorros e
                WHERE e.fecha_movimiento <= CAST(:fechaCorte AS DATE)
                GROUP BY
                    e.id_cuenta_ahorro
            ),

            base AS (
                SELECT c.id_datos_personal, c.id_cuenta_ahorro,
                    TRIM(c.codigo_cuenta) AS cuenta,
                    LPAD(a.codigo_agencia, 2, '0') AS codigo_agencia,
                    a.nombre_agencia AS agencia,
                    LPAD(f.codigo_forma, 2, '0') AS codigo_forma,
                    f.nombre_forma AS forma,
                    c.estado_cuenta_cuenta AS codigo_estado,
                    ea.descripcion_estado_ahorro AS estado_actual,
                    c.fecha_estado_cuenta AS fecha_estado,
                    c.fecha_apertura_cuenta AS fecha_apertura_cuenta,
                    m.fecha_ultimo_movimiento,
                    m.total_creditos - m.total_debitos AS saldo_corte
                FROM depositos.cuentas_ahorro c
                JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = c.id_forma_ahorro
                LEFT JOIN depositos.estados_ahorros ea ON ea.codigo_estado_ahorro = c.estado_cuenta_cuenta
                JOIN mov m ON m.id_cuenta_ahorro = c.id_cuenta_ahorro
                WHERE c.id_agencia IN (:agencias)
                  AND (:agencia = '0' OR c.id_agencia = CAST(:agencia AS INTEGER))
                  AND (:codigoForma = '0' OR LPAD(f.codigo_forma, 2, '0') = :codigoForma)
            ),
            personas AS (
                SELECT DISTINCT h.id_datos_personal,
                    h.documento,
                    h.tipo_persona,
                    h.tipo_documento,
                    h.nombres,
                    h.primer_apellido,
                    h.segundo_apellido,
                    h.fecha_documento,
                    h.fecha_nacimiento,
                    h.fecha_apertura,
                    h.fecha_actualizacion,
                    h.cabeza_familia,
                    h.estrato_social,
                    h.numero_hijos,
                    h.personas_a_cargo,
                    h.codigo_actividad_ses,
                    h.codigo_actividad_dian,
                    h.barrio,
                    h.telefono,
                    h.celular_uno,
                    h.celular_dos,
                    h.correo_personal,
                    h.valor_salario,
                    h.valor_pension,
                    h.ingresos_arriendo,
                    h.ingresos_comisiones,
                    h.otros_ingresos,
                    h.egresos_familiares,
                    h.egresos_arriendo,
                    h.egresos_credito,
                    h.otros_egresos,
                    h.total_activos,
                    h.total_pasivos,
                    h.nombre_empresa,
                    h.telefono_empresa,
                    h.celular_empresa,
                    h.correo_empresa,
                    h.fecha_vinculacion,
                    h.recibe_llamadas,
                    h.recibe_msm,
                    h.recibe_emails,
                    h.recibe_cartas,
                    h.recibe_redes_sociales
                FROM reporting.vw_hoja_vida_general_total_reciente h
                WHERE h.id_datos_personal IN (SELECT id_datos_personal FROM base WHERE saldo_corte <> 0)
            )
            SELECT b.*, p.documento, p.tipo_persona, p.tipo_documento, p.nombres, p.primer_apellido, p.segundo_apellido, p.fecha_documento, p.fecha_nacimiento, p.fecha_apertura, p.fecha_actualizacion, p.cabeza_familia, p.estrato_social, p.numero_hijos, p.personas_a_cargo, p.codigo_actividad_ses, p.codigo_actividad_dian, p.barrio, p.telefono, p.celular_uno, p.celular_dos, p.correo_personal, p.valor_salario, p.valor_pension, p.ingresos_arriendo, p.ingresos_comisiones, p.otros_ingresos, p.egresos_familiares, p.egresos_arriendo, p.egresos_credito, p.otros_egresos, p.total_activos, p.total_pasivos, p.nombre_empresa, p.telefono_empresa, p.celular_empresa, p.correo_empresa, p.fecha_vinculacion, p.recibe_llamadas, p.recibe_msm, p.recibe_emails, p.recibe_cartas, p.recibe_redes_sociales
            FROM base b
            LEFT JOIN personas p ON p.id_datos_personal = b.id_datos_personal
            WHERE b.saldo_corte <> 0
              AND (:tipoPersona = '0' OR TRIM(CAST(p.tipo_persona AS TEXT)) = :tipoPersona)
            ORDER BY b.codigo_agencia, b.codigo_forma, b.cuenta
            """;
        return jdbc.queryForList(sql, Map.of("fechaCorte", fechaCorte, "agencia", agencia, "codigoForma", codigoForma, "agencias", agencias, "tipoPersona", tipoPersona));
    }
}
