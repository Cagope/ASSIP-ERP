package co.assip.erp.cdat.informes.intereses_retencion;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.time.LocalDate;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class CdatInteresesRetencionRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<Map<String,Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias WHERE id_agencia IN (:ids) ORDER BY codigo_agencia", Map.of("ids",ids));
    }
    public List<Map<String,Object>> movimientos(LocalDate desde, LocalDate hasta, List<Integer> ids) {
        return jdbc.queryForList("""
            WITH m AS (
                SELECT id_cuenta_cdat, fecha_movimiento::date AS fecha,
                    hora_movimiento, tipo_movimiento, descripcion_movimiento,
                    tipo_comprobante, numero_comprobante::text AS numero_comprobante,
                    COALESCE(valor_debito,0) AS valor_debito,
                    COALESCE(valor_credito,0) AS valor_credito,
                    CASE WHEN tipo_movimiento='005' THEN COALESCE(valor_credito,0)-COALESCE(valor_debito,0) ELSE 0 END AS causado,
                    CASE WHEN tipo_movimiento='055' THEN COALESCE(valor_debito,0)-COALESCE(valor_credito,0) ELSE 0 END AS pagado,
                    CASE WHEN tipo_movimiento='056' THEN COALESCE(valor_debito,0)-COALESCE(valor_credito,0) ELSE 0 END AS retencion,
                    CASE WHEN tipo_movimiento='006' THEN COALESCE(valor_credito,0)-COALESCE(valor_debito,0) ELSE 0 END AS reversion
                FROM cdat.vw_cdat_extractos_total
                WHERE fecha_movimiento BETWEEN :desde AND :hasta
                  AND tipo_movimiento IN ('005','055','056','006')
            )
            SELECT m.*, c.codigo_cdat, c.codigo_agencia, c.documento,
                COALESCE(NULLIF(c.nombre_completo_apellidos,''),c.nombre_completo_nombres) AS titular,
                c.estado_cdat AS estado, m.retencion-m.reversion AS neta
            FROM m
            JOIN LATERAL (
                SELECT * FROM cdat.vw_cdat_cuentas_total_extendida c
                WHERE c.id_cuenta_cdat=m.id_cuenta_cdat AND c.id_agencia IN (:ids)
                ORDER BY c.documento, c.nombre_completo_apellidos, c.nombre_completo_nombres
                LIMIT 1
            ) c ON true
            ORDER BY m.fecha,m.hora_movimiento,c.codigo_agencia,c.codigo_cdat,m.numero_comprobante
            """, Map.of("desde",desde,"hasta",hasta,"ids",ids));
    }
}
