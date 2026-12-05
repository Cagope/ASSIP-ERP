package co.assip.erp.contabilidad.dian.formatos.formato1008;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class Formato1008Repository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias() {
        return jdbc.queryForList("""
            SELECT id_agencia, codigo_agencia, nombre_agencia
            FROM general.datos_agencias
            WHERE TRIM(codigo_agencia) <> '00'
            ORDER BY codigo_agencia
            """, Map.of());
    }

    public List<Map<String, Object>> conceptos(int ano) {
        return jdbc.queryForList("""
            SELECT c.codigo_concepto, c.nombre_concepto
            FROM contabilidad.dian_formatos_conceptos c
            JOIN contabilidad.dian_formatos f ON f.id_formato = c.id_formato
            WHERE f.codigo_formato = '1008' AND f.activo AND c.activo
              AND c.ano_gravable = :ano
            ORDER BY c.codigo_concepto
            """, Map.of("ano", ano));
    }

    // Saldo inicial al cierre anterior más movimientos del año gravable.
    public List<Map<String, Object>> saldos(int ano, List<Integer> ids) {
        return jdbc.queryForList("""
            WITH reglas AS (
                SELECT DISTINCT c.codigo_concepto AS concepto,
                       k.codigo_columna AS columna, p.codigo_cuenta,
                       p.operacion, p.metodo
                FROM contabilidad.dian_formatos_parametrizacion p
                JOIN contabilidad.dian_formatos_conceptos c USING (id_formato_concepto)
                JOIN contabilidad.dian_formatos_columnas k USING (id_formato_columna)
                JOIN contabilidad.dian_formatos f ON f.id_formato = c.id_formato
                WHERE f.codigo_formato = '1008' AND f.activo AND c.activo AND k.activo
                  AND p.activo AND c.ano_gravable = :ano AND k.ano_gravable = :ano
                  AND k.id_formato = c.id_formato
                  AND p.metodo = 'DIRECTO' AND p.operacion = 'SALDO'
                  AND k.codigo_columna = 'SALDO_CUENTAS_POR_COBRAR'
            ), iniciales AS (
                SELECT a.id_agencia, a.id_catalogo_cuenta, a.id_datos_personal,
                       SUM(a.valor_saldo) AS saldo_inicial,
                       COUNT(*) AS duplicados,
                       COUNT(*) FILTER (WHERE a.valor_saldo IS NULL) AS nulos
                FROM contabilidad.saldos_terceros a
                WHERE a.id_agencia IN (:ids)
                GROUP BY a.id_agencia, a.id_catalogo_cuenta, a.id_datos_personal
            ), movimientos AS (
                SELECT a.id_agencia, a.id_catalogo_cuenta, a.id_datos_personal,
                       SUM(COALESCE(a.valor_debito, 0)) AS debito,
                       SUM(COALESCE(a.valor_credito, 0)) AS credito
                FROM contabilidad.auxiliares_contables a
                WHERE a.id_agencia IN (:ids)
                  AND a.fecha_auxiliar >= make_date(:ano, 1, 1)
                  AND a.fecha_auxiliar < make_date(:ano + 1, 1, 1)
                  AND a.estado_movimiento = 'C'
                  AND a.tipo_comprobante IS DISTINCT FROM 'CX'
                GROUP BY a.id_agencia, a.id_catalogo_cuenta, a.id_datos_personal
            ), componentes AS (
                SELECT id_agencia, id_catalogo_cuenta, id_datos_personal,
                       saldo_inicial, 0::numeric AS debito, 0::numeric AS credito,
                       duplicados, nulos
                FROM iniciales
                UNION ALL
                SELECT id_agencia, id_catalogo_cuenta, id_datos_personal,
                       0::numeric, debito, credito, 0::bigint, 0::bigint
                FROM movimientos
            ), acumulados AS (
                SELECT id_agencia, id_catalogo_cuenta, id_datos_personal,
                       SUM(saldo_inicial) AS saldo_inicial,
                       SUM(debito) AS debito, SUM(credito) AS credito,
                       MAX(duplicados) AS duplicados, SUM(nulos) AS nulos
                FROM componentes
                GROUP BY id_agencia, id_catalogo_cuenta, id_datos_personal
            ), saldos AS (
                SELECT a.id_agencia, a.id_catalogo_cuenta, a.id_datos_personal,
                       cc.codigo_cuenta, cc.nombre_cuenta, cc.naturaleza_cuenta,
                       a.saldo_inicial, a.debito, a.credito, a.duplicados,
                       CASE WHEN a.nulos > 0 THEN NULL
                            ELSE a.saldo_inicial + a.debito - a.credito
                       END AS saldo
                FROM acumulados a
                JOIN contabilidad.catalogo_cuentas cc
                  ON cc.id_catalogo_cuenta = a.id_catalogo_cuenta
                 AND cc.id_agencia = a.id_agencia
                WHERE EXISTS (
                    SELECT 1 FROM reglas r WHERE r.codigo_cuenta = cc.codigo_cuenta
                )
            )
            SELECT a.*, r.concepto, r.columna, r.operacion, r.metodo, a.saldo AS valor,
                   ga.codigo_agencia AS agencia, dp.tipo_persona, td.tipo_documento_dian AS tipo_documento,
                   dp.documento, dp.nombres, dp.primer_apellido, dp.segundo_apellido,
                   u.direccion, d.codigo_departamento AS departamento, c.codigo_ciudad AS ciudad,
                   p.codigo_pais AS pais
            FROM saldos a JOIN reglas r ON r.codigo_cuenta = a.codigo_cuenta
            JOIN general.datos_agencias ga ON ga.id_agencia = a.id_agencia
            LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal = a.id_datos_personal
            LEFT JOIN catalogos.tipos_documentos td ON td.tipo_documento = dp.tipo_documento
            LEFT JOIN LATERAL (
                SELECT u.* FROM hoja_vida.ubicaciones u WHERE u.id_datos_personal = a.id_datos_personal
                ORDER BY u.fecha_edicion DESC NULLS LAST, u.id_ubicacion DESC LIMIT 1
            ) u ON TRUE
            LEFT JOIN catalogos.departamentos d ON d.id_departamento = u.id_departamento
            LEFT JOIN catalogos.ciudades c ON c.id_ciudad = u.id_ciudad
            LEFT JOIN catalogos.paises p ON p.id_pais = u.id_pais
            ORDER BY r.concepto, td.tipo_documento_dian, dp.documento, a.id_agencia, a.codigo_cuenta, a.id_datos_personal
            """, Map.of("ano", ano, "ids", ids));
    }
}
