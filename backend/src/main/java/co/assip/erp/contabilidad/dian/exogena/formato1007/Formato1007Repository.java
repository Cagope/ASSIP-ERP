package co.assip.erp.contabilidad.dian.formatos.formato1007;

import java.util.*;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class Formato1007Repository {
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
            WHERE f.codigo_formato = '1007' AND f.activo AND c.activo
              AND c.ano_gravable = :ano
            ORDER BY c.codigo_concepto
            """, Map.of("ano", ano));
    }

    // El filtro de concepto se aplica después de detectar conflictos globales.
    public List<Map<String, Object>> movimientos(int ano, List<Integer> ids) {
        return movimientos(ano, ids, false);
    }

    public List<Map<String, Object>> movimientos(int ano, List<Integer> ids, boolean soporteCompleto) {
        return jdbc.queryForList("""
            WITH reglas AS (
                SELECT c.codigo_concepto AS concepto, k.codigo_columna AS columna,
                       p.codigo_cuenta, p.codigo_cuenta_principal, p.operacion, p.metodo
                FROM contabilidad.dian_formatos_parametrizacion p
                JOIN contabilidad.dian_formatos_conceptos c USING (id_formato_concepto)
                JOIN contabilidad.dian_formatos_columnas k USING (id_formato_columna)
                JOIN contabilidad.dian_formatos f ON f.id_formato = c.id_formato
                WHERE f.codigo_formato = '1007' AND f.activo AND c.activo AND k.activo
                  AND p.activo AND c.ano_gravable = :ano AND k.ano_gravable = :ano
                  AND k.id_formato = c.id_formato
                  AND p.metodo = 'DIRECTO' AND p.operacion = 'CD'
                  AND k.codigo_columna = 'INGRESOS_BRUTOS'
            ), auxiliares AS (
                SELECT a.id_auxiliar_contable, a.id_agencia, a.fecha_auxiliar,
                       a.tipo_comprobante, a.numero_comprobante, a.id_datos_personal,
                       a.detalle_movimiento, a.estado_movimiento, cc.codigo_cuenta, cc.nombre_cuenta,
                       NULLIF(UPPER(TRIM(a.detalle_movimiento)), '') AS detalle,
                       COALESCE(a.valor_debito, 0) AS debito,
                       COALESCE(a.valor_credito, 0) AS credito,
                       COALESCE(a.valor_base, 0) AS base
                FROM contabilidad.auxiliares_contables a
                JOIN contabilidad.catalogo_cuentas cc ON cc.id_catalogo_cuenta = a.id_catalogo_cuenta
                WHERE a.id_agencia IN (:ids) AND a.fecha_auxiliar >= :desde
                  AND a.fecha_auxiliar < :hasta
                  AND (:soporteCompleto OR (a.estado_movimiento = 'C' AND a.tipo_comprobante <> 'CX'))
                  AND EXISTS (SELECT 1 FROM reglas r WHERE r.codigo_cuenta = cc.codigo_cuenta
                      OR r.codigo_cuenta_principal = cc.codigo_cuenta)
            ), salida AS (
                SELECT a.id_auxiliar_contable, r.concepto, r.columna,
                       r.operacion, r.metodo, a.credito - a.debito AS valor,
                       (a.estado_movimiento = 'C' AND a.tipo_comprobante <> 'CX') AS coincidencia
                FROM reglas r
                JOIN auxiliares a ON a.codigo_cuenta = r.codigo_cuenta
            )
            SELECT a.*, r.concepto, r.columna, r.operacion, r.metodo, r.valor, r.coincidencia,
                   FALSE AS conflicto,
                   ga.codigo_agencia AS agencia, dp.tipo_persona, td.tipo_documento_dian AS tipo_documento,
                   dp.documento, dp.nombres, dp.primer_apellido, dp.segundo_apellido,
                   u.direccion, d.codigo_departamento AS departamento, c.codigo_ciudad AS ciudad,
                   p.codigo_pais AS pais
            FROM salida r JOIN auxiliares a USING (id_auxiliar_contable)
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
            WHERE :soporteCompleto OR r.valor <> 0
            ORDER BY r.concepto, td.tipo_documento_dian, dp.documento, a.id_auxiliar_contable
            """, Map.of("ano", ano, "ids", ids, "soporteCompleto", soporteCompleto, "desde", LocalDate.of(ano, 1, 1),
                         "hasta", LocalDate.of(ano + 1, 1, 1)));
    }
}
