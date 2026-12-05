package co.assip.erp.cajas.informes.general;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class InformeGeneralRepository {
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

    public List<Map<String, Object>> provisiones(Integer agencia, LocalDate fecha, Long caja) {
        return jdbc.queryForList("""
            SELECT p.id_provision AS "idProvision", c.codigo_caja AS "codigoCaja",
                   c.descripcion AS "nombreCaja", c.tipo_caja AS "tipoCaja", p.estado,
                   p.efectivo_inicio AS "efectivoInicio", p.cheques_inicio AS "chequesInicio",
                   p.efectivo_fin AS "efectivoCierre", p.cheques_fin AS "chequesCierre"
            FROM cajas.provisiones_diarias p JOIN cajas.cajas c ON c.id_caja = p.id_caja
            WHERE c.id_agencia = ? AND p.fecha_contable = ?
              AND (CAST(? AS bigint) IS NULL OR c.id_caja = ?)
            ORDER BY c.codigo_caja, p.id_provision
            """, agencia, fecha, caja, caja);
    }

    public List<Map<String, Object>> movimientos(Integer agencia, LocalDate fecha, Long caja) {
        return jdbc.queryForList("""
            SELECT m.id_provision AS "idProvision", c.codigo_caja AS "codigoCaja",
                   CAST(m.hora_movimiento AS varchar) AS hora,
                   d.codigo_departamento AS "codigoDepartamento", d.nombre_departamento AS departamento,
                   o.codigo_operacion AS "codigoOperacion", o.nombre_operacion AS operacion,
                   m.numero_documento AS documento, m.codigo_referencia AS referencia,
                   m.concepto, m.medio_pago AS "medioPago", m.naturaleza, m.valor,
                   m.tipo_comprobante AS "tipoComprobante", m.numero_comprobante AS "numeroComprobante",
                   CASE WHEN o.codigo_operacion IN ('PROVISION_CAJA','REEMBOLSO_CAJA') THEN o.codigo_operacion
                        WHEN o.codigo_operacion IN ('ENTRADA_CHEQUE','SALIDA_CHEQUE')
                         AND EXISTS (SELECT 1 FROM cajas.movimientos_caja x
                            JOIN cajas.cajas cx ON cx.id_caja = x.id_caja
                            JOIN cajas.operaciones_caja ox ON ox.id_operacion_caja = x.id_operacion_caja
                            WHERE cx.id_agencia = c.id_agencia AND x.id_caja <> m.id_caja
                              AND x.fecha_contable = m.fecha_contable AND x.estado = 'REGISTRADO'
                              AND x.tabla_origen = m.tabla_origen AND x.id_origen = m.id_origen
                              AND x.tipo_comprobante = m.tipo_comprobante AND x.numero_comprobante = m.numero_comprobante
                              AND x.valor = m.valor AND x.medio_pago = 'CHEQUE'
                              AND ((o.codigo_operacion = 'ENTRADA_CHEQUE' AND ox.codigo_operacion = 'SALIDA_CHEQUE' AND x.naturaleza = 'EGRESO')
                                OR (o.codigo_operacion = 'SALIDA_CHEQUE' AND ox.codigo_operacion = 'ENTRADA_CHEQUE' AND x.naturaleza = 'INGRESO')))
                        THEN 'TRASLADO_CHEQUE' ELSE 'EXTERNO' END AS grupo
            FROM cajas.movimientos_caja m
            JOIN cajas.cajas c ON c.id_caja = m.id_caja
            JOIN cajas.operaciones_caja o ON o.id_operacion_caja = m.id_operacion_caja
            LEFT JOIN cajas.departamentos_operativos d ON d.id_departamento_operativo = m.id_departamento_operativo
            WHERE c.id_agencia = ? AND m.fecha_contable = ? AND m.estado = 'REGISTRADO'
              AND (CAST(? AS bigint) IS NULL OR c.id_caja = ?)
            ORDER BY c.codigo_caja, m.hora_movimiento, m.id_movimiento_caja
            """, agencia, fecha, caja, caja);
    }
}
