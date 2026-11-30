package co.assip.erp.depositos.informes.ahorros_sin_aportes;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import lombok.RequiredArgsConstructor;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class AhorrosSinAportesRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String,Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("""
            SELECT id_agencia AS id, LPAD(codigo_agencia,2,'0') AS codigo,
                   nombre_agencia AS nombre
            FROM general.datos_agencias WHERE id_agencia IN (:ids)
            ORDER BY codigo_agencia
            """, Map.of("ids", ids));
    }

    public List<Map<String,Object>> formas(List<Integer> ids) {
        return jdbc.queryForList("""
            SELECT DISTINCT LPAD(codigo_forma,2,'0') AS codigo, nombre_forma AS nombre
            FROM depositos.formas_ahorro
            WHERE id_agencia IN (:ids) AND LPAD(codigo_forma,2,'0') <> '01'
            ORDER BY codigo, nombre
            """, Map.of("ids", ids));
    }

    public List<Map<String,Object>> consultar(String fecha, List<Integer> ids, String forma) {
        return jdbc.queryForList("""
            WITH base AS (
                SELECT c.id_cuenta_ahorro, c.id_agencia,
                       LPAD(a.codigo_agencia,2,'0') AS agencia,
                       LPAD(f.codigo_forma,2,'0') AS forma,
                       f.nombre_forma, TRIM(c.codigo_cuenta) AS cuenta,
                       TRIM(dp.documento) AS documento,
                       TRIM(concat_ws(' ',dp.primer_apellido,dp.segundo_apellido,dp.nombres)) AS nombre,
                       COALESCE(ea.descripcion_estado_ahorro,c.estado_cuenta_cuenta) AS estado,
                       ROUND(COALESCE(SUM(e.valor_credito),0)-COALESCE(SUM(e.valor_debito),0),2) AS saldo
                FROM depositos.cuentas_ahorro c
                JOIN general.datos_agencias a ON a.id_agencia=c.id_agencia
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro=c.id_forma_ahorro
                JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal=c.id_datos_personal
                LEFT JOIN depositos.estados_ahorros ea ON ea.codigo_estado_ahorro=c.estado_cuenta_cuenta
                LEFT JOIN depositos.extractos_cuentas_ahorros e ON e.id_cuenta_ahorro=c.id_cuenta_ahorro
                    AND e.fecha_movimiento <= CAST(:fecha AS DATE)
                WHERE c.id_agencia IN (:ids) AND c.fecha_apertura_cuenta <= CAST(:fecha AS DATE)
                GROUP BY c.id_cuenta_ahorro,c.id_agencia,a.codigo_agencia,f.codigo_forma,
                         f.nombre_forma,c.codigo_cuenta,dp.documento,dp.primer_apellido,
                         dp.segundo_apellido,dp.nombres,ea.descripcion_estado_ahorro,c.estado_cuenta_cuenta
            ), aportes AS (
                SELECT id_agencia, documento, SUM(saldo) AS saldo,
                       BOOL_OR(saldo > 0) AS positivo
                FROM base WHERE forma='01' GROUP BY id_agencia,documento
            )
            SELECT b.agencia, b.forma, b.nombre_forma AS "nombreForma", b.cuenta,
                   b.documento,b.nombre,b.estado,b.saldo AS ahorros,
                   COALESCE(a.saldo,0) AS aportes,
                   CASE WHEN a.documento IS NULL THEN 'SIN CUENTA DE APORTES'
                        ELSE 'SIN SALDO POSITIVO EN APORTES' END AS observacion
            FROM base b LEFT JOIN aportes a ON a.id_agencia=b.id_agencia AND a.documento=b.documento
            WHERE b.forma <> '01' AND b.saldo > 0 AND NOT COALESCE(a.positivo,false)
              AND (:forma='0' OR b.forma=:forma)
            ORDER BY b.agencia,b.forma,b.cuenta
            """, Map.of("fecha",fecha,"ids",ids,"forma",forma));
    }
}
