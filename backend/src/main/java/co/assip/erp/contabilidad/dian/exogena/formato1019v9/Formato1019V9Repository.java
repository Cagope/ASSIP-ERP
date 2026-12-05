package co.assip.erp.contabilidad.dian.exogena.formato1019v9;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

@Repository
@RequiredArgsConstructor
public class Formato1019V9Repository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("""
            SELECT id_agencia, codigo_agencia, nombre_agencia
            FROM general.datos_agencias
            WHERE id_agencia IN (:ids) AND codigo_agencia <> '00'
            ORDER BY codigo_agencia
            """, Map.of("ids", ids));
    }

    public Map<String, Object> institucion() {
        return jdbc.queryForMap("""
            SELECT direccion_agencia FROM general.datos_agencias
            WHERE codigo_agencia = '00'
            """, Map.of());
    }

    // El saldo histórico incluye todos los movimientos, incluso los traslados.
    public List<Map<String, Object>> cuentas(List<Integer> ids, LocalDate inicio, LocalDate fin) {
        return jdbc.queryForList("""
            WITH cuentas AS (
                SELECT c.id_cuenta_ahorro, c.id_datos_personal,
                       TRIM(a.codigo_agencia) || TRIM(f.codigo_forma) || TRIM(c.codigo_cuenta) AS codigo,
                       f.tipo_cuenta_dian_1019 AS tipo_cuenta
                FROM depositos.cuentas_ahorro c
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = c.id_forma_ahorro
                JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
                WHERE c.id_agencia IN (:ids)
                  AND f.tipo_cuenta_dian_1019 IS NOT NULL
                  AND c.estado_cuenta_cuenta <> 'T'
                  AND c.fecha_apertura_cuenta <= :fin
            ), historico AS (
                SELECT e.id_cuenta_ahorro,
                       SUM(COALESCE(e.valor_credito,0)-COALESCE(e.valor_debito,0))
                           FILTER (WHERE e.fecha_movimiento < :inicio) AS inicial,
                       SUM(COALESCE(e.valor_credito,0)-COALESCE(e.valor_debito,0)) AS anual
                FROM depositos.extractos_cuentas_ahorros e
                JOIN cuentas c USING (id_cuenta_ahorro)
                WHERE e.fecha_movimiento <= :anual
                GROUP BY e.id_cuenta_ahorro
            ), movimientos AS (
                SELECT e.id_cuenta_ahorro, e.fecha_movimiento,
                       COALESCE(e.valor_credito,0) AS credito,
                       COALESCE(e.valor_debito,0) AS debito,
                       t.accion_movimiento, t.reporta_dian_1019,
                       COALESCE(h.inicial,0) + SUM(COALESCE(e.valor_credito,0)-COALESCE(e.valor_debito,0)) OVER (
                           PARTITION BY e.id_cuenta_ahorro
                           ORDER BY e.fecha_movimiento, e.hora_movimiento, e.id_extracto_cuenta_ahorro
                           ROWS UNBOUNDED PRECEDING
                       ) AS saldo
                FROM depositos.extractos_cuentas_ahorros e
                JOIN cuentas c USING (id_cuenta_ahorro)
                LEFT JOIN historico h USING (id_cuenta_ahorro)
                LEFT JOIN depositos.tipo_movimiento t ON t.codigo_movimiento = e.tipo_movimiento
                WHERE e.fecha_movimiento BETWEEN :inicio AND :fin
            ), resumen AS (
                SELECT id_cuenta_ahorro, MAX(saldo) AS maximo, MIN(saldo) AS minimo,
                       SUM(credito-debito) AS neto,
                       SUM(credito) FILTER (WHERE reporta_dian_1019 AND accion_movimiento='S') AS creditos,
                       COUNT(*) FILTER (WHERE reporta_dian_1019 AND accion_movimiento='S') AS cantidad_creditos,
                       SUM(debito) FILTER (WHERE reporta_dian_1019 AND accion_movimiento='R') AS debitos,
                       COUNT(*) FILTER (WHERE reporta_dian_1019 AND accion_movimiento='R') AS cantidad_debitos,
                       COUNT(*) FILTER (WHERE reporta_dian_1019 IS NULL OR accion_movimiento IS NULL) AS sin_catalogo
                FROM movimientos GROUP BY id_cuenta_ahorro
            ), diarios AS (
                SELECT id_cuenta_ahorro, fecha_movimiento,
                       SUM(credito-debito) AS neto, SUM(credito) AS credito
                FROM movimientos GROUP BY id_cuenta_ahorro, fecha_movimiento
            ), calendario AS (
                SELECT c.id_cuenta_ahorro,
                       COALESCE(h.inicial,0) + SUM(COALESCE(d.neto,0)) OVER (
                           PARTITION BY c.id_cuenta_ahorro ORDER BY dia.fecha
                       ) AS saldo,
                       COALESCE(d.credito,0) AS credito
                FROM cuentas c
                CROSS JOIN generate_series(CAST(:inicio AS date), CAST(:fin AS date), interval '1 day') dia(fecha)
                LEFT JOIN historico h USING (id_cuenta_ahorro)
                LEFT JOIN diarios d ON d.id_cuenta_ahorro=c.id_cuenta_ahorro AND d.fecha_movimiento=dia.fecha
            ), estadisticas AS (
                SELECT id_cuenta_ahorro, AVG(saldo) AS promedio,
                       (ARRAY_AGG(saldo ORDER BY saldo))[(COUNT(*)/2+1)::int] AS mediana,
                       (ARRAY_AGG(credito ORDER BY credito))[(COUNT(*)/2+1)::int] AS mediana_creditos
                FROM calendario GROUP BY id_cuenta_ahorro
            )
            SELECT c.*, p.documento, p.tipo_persona, p.nombres, p.primer_apellido, p.segundo_apellido,
                   td.tipo_documento_dian, td.tipo_dv, u.direccion, dep.codigo_departamento, ci.codigo_ciudad,
                   COALESCE(h.anual,0) AS anual,
                   COALESCE(h.inicial,0)+COALESCE(r.neto,0) AS saldo,
                   GREATEST(COALESCE(h.inicial,0),r.maximo) AS maximo,
                   LEAST(COALESCE(h.inicial,0),r.minimo) AS minimo,
                   s.promedio, s.mediana, s.mediana_creditos,
                   COALESCE(r.creditos,0) AS creditos, COALESCE(r.debitos,0) AS debitos,
                   COALESCE(r.cantidad_creditos,0) AS cantidad_creditos,
                   COALESCE(r.cantidad_debitos,0) AS cantidad_debitos,
                   COALESCE(r.sin_catalogo,0) AS sin_catalogo,
                   r.id_cuenta_ahorro IS NOT NULL AS tiene_movimientos
            FROM cuentas c
            LEFT JOIN historico h USING (id_cuenta_ahorro)
            LEFT JOIN resumen r USING (id_cuenta_ahorro)
            JOIN estadisticas s USING (id_cuenta_ahorro)
            LEFT JOIN hoja_vida.datos_personales p ON p.id_datos_personal=c.id_datos_personal
            LEFT JOIN catalogos.tipos_documentos td ON td.tipo_documento=p.tipo_documento
            LEFT JOIN LATERAL (
                SELECT u.* FROM hoja_vida.ubicaciones u WHERE u.id_datos_personal=p.id_datos_personal
                ORDER BY u.fecha_edicion DESC NULLS LAST, u.id_ubicacion DESC LIMIT 1
            ) u ON TRUE
            LEFT JOIN catalogos.departamentos dep ON dep.id_departamento=u.id_departamento
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad=u.id_ciudad
            ORDER BY td.tipo_documento_dian, p.documento, c.codigo
            """, Map.of("ids", ids, "inicio", inicio, "fin", fin,
                "anual", LocalDate.of(inicio.getYear(), 12, 31)));
    }
}
