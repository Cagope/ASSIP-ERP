package co.assip.erp.cajas.informes.departamento;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class InformeDepartamentoRepository {
    private final JdbcTemplate jdbc;

    public List<Map<String, Object>> agencias() {
        return jdbc.queryForList("""
            SELECT id_agencia AS "idAgencia", codigo_agencia AS "codigoAgencia",
                   nombre_agencia AS "nombreAgencia"
            FROM general.datos_agencias ORDER BY codigo_agencia
            """);
    }

    public List<Map<String, Object>> cajas(Integer agencia) {
        return jdbc.queryForList("""
            SELECT id_caja AS "idCaja", codigo_caja AS "codigoCaja",
                   descripcion AS "nombreCaja", tipo_caja AS "tipoCaja"
            FROM cajas.cajas WHERE id_agencia = ? ORDER BY codigo_caja
            """, agencia);
    }

    public List<Map<String, Object>> departamentos(Integer agencia) {
        return jdbc.queryForList("""
            SELECT DISTINCT 'F:' || TRIM(codigo_forma) AS clave,
                   TRIM(codigo_forma) AS codigo, nombre_forma AS nombre
            FROM depositos.formas_ahorro WHERE id_agencia = ?
            UNION
            SELECT 'D:' || TRIM(codigo_departamento), TRIM(codigo_departamento),
                   nombre_departamento
            FROM cajas.departamentos_operativos WHERE codigo_departamento <> '00'
            UNION SELECT 'R', '', 'RETIRO INTEGRAL ASOCIADO'
            UNION SELECT 'S', '', 'SIN CLASIFICACION'
            ORDER BY codigo, nombre
            """, agencia);
    }

    // Las relaciones por identificador evitan multiplicar movimientos por número de cuenta.
    public List<Map<String, Object>> movimientos(Integer agencia, LocalDate fecha, Long caja) {
        return jdbc.queryForList("""
            SELECT c.codigo_caja AS "codigoCaja", c.descripcion AS "nombreCaja",
                   CAST(m.hora_movimiento AS varchar) AS hora,
                   CASE WHEN d.codigo_departamento = '00' THEN
                       CASE WHEN f.id_forma_ahorro IS NOT NULL THEN 'F:' || TRIM(f.codigo_forma)
                            WHEN m.proceso_origen = 'RETIRO_INTEGRAL_ASOCIADO' THEN 'R'
                            ELSE 'S' END
                       WHEN d.id_departamento_operativo IS NULL THEN 'S'
                       ELSE 'D:' || TRIM(d.codigo_departamento) END AS clave,
                   CASE WHEN d.codigo_departamento = '00' THEN COALESCE(TRIM(f.codigo_forma), '')
                        ELSE COALESCE(TRIM(d.codigo_departamento), '') END AS codigo,
                   CASE WHEN d.codigo_departamento = '00' THEN
                       COALESCE(f.nombre_forma, CASE WHEN m.proceso_origen = 'RETIRO_INTEGRAL_ASOCIADO'
                           THEN 'RETIRO INTEGRAL ASOCIADO' ELSE 'SIN CLASIFICACION' END)
                       ELSE COALESCE(d.nombre_departamento, 'SIN CLASIFICACION') END AS departamento,
                   o.codigo_operacion AS "codigoOperacion", o.nombre_operacion AS operacion,
                   m.numero_documento AS documento, m.codigo_referencia AS referencia,
                   m.concepto, m.medio_pago AS "medioPago", m.naturaleza, m.valor,
                   m.tipo_comprobante AS "tipoComprobante", m.numero_comprobante AS "numeroComprobante"
            FROM cajas.movimientos_caja m
            JOIN cajas.cajas c ON c.id_caja = m.id_caja
            LEFT JOIN cajas.operaciones_caja o ON o.id_operacion_caja = m.id_operacion_caja
            LEFT JOIN cajas.departamentos_operativos d ON d.id_departamento_operativo = m.id_departamento_operativo
            LEFT JOIN cajas.recaudos_convenios rc ON m.tabla_origen = 'cajas.recaudos_convenios'
                AND rc.id_recaudo_convenio = m.id_origen
            LEFT JOIN cajas.convenios_recaudo cr ON cr.id_convenio = rc.id_convenio
            LEFT JOIN depositos.cuentas_ahorro ca ON ca.id_cuenta_ahorro = CASE
                WHEN m.tabla_origen = 'depositos.cuentas_ahorro' THEN m.id_origen
                WHEN m.tabla_origen = 'cajas.recaudos_convenios' THEN cr.id_cuenta_ahorro END
            LEFT JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = ca.id_forma_ahorro
            WHERE c.id_agencia = ? AND m.fecha_contable = ? AND m.estado = 'REGISTRADO'
              AND (CAST(? AS bigint) IS NULL OR c.id_caja = ?)
            ORDER BY codigo, departamento, c.codigo_caja, m.hora_movimiento, m.id_movimiento_caja
            """, agencia, fecha, caja, caja);
    }
}
