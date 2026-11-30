package co.assip.erp.cdat.informes.por_tipo_movimiento;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.time.LocalDate;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class CdatPorTipoMovimientoRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<Map<String,Object>> agencias(List<Integer> ids) {
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias WHERE id_agencia IN (:ids) ORDER BY codigo_agencia", Map.of("ids",ids));
    }
    public List<Map<String,Object>> tipos() {
        return jdbc.queryForList("SELECT TRIM(codigo_movimiento) AS codigo_movimiento, descripcion FROM cdat.tipos_movimientos_cdats ORDER BY codigo_movimiento", Map.of());
    }
    public List<Map<String,Object>> movimientos(LocalDate desde, LocalDate hasta, List<Integer> ids, String tipoMovimiento) {
        return jdbc.queryForList("""
            WITH m AS (
                SELECT id_cuenta_cdat, fecha_movimiento::date AS fecha,
                    hora_movimiento, tipo_movimiento, descripcion_movimiento,
                    tipo_comprobante, numero_comprobante::text AS numero_comprobante,
                    COALESCE(valor_debito,0) AS valor_debito,
                    COALESCE(valor_credito,0) AS valor_credito,
                    COALESCE(valor_debito,0) AS debitos,
                    COALESCE(valor_credito,0) AS creditos
                FROM cdat.vw_cdat_extractos_total
                WHERE fecha_movimiento >= :desde AND fecha_movimiento < CAST(:hasta AS date) + 1
                  AND TRIM(tipo_movimiento) = :tipoMovimiento

            )
            SELECT m.*, c.codigo_cdat, c.codigo_agencia, c.documento,
                COALESCE(NULLIF(c.nombre_completo_apellidos,''),c.nombre_completo_nombres) AS titular,
                c.estado_cdat AS estado, m.creditos-m.debitos AS neto
            FROM m
            JOIN LATERAL (
                SELECT * FROM cdat.vw_cdat_cuentas_total_extendida c
                WHERE c.id_cuenta_cdat=m.id_cuenta_cdat AND c.id_agencia IN (:ids)
                ORDER BY c.documento, c.nombre_completo_apellidos, c.nombre_completo_nombres
                LIMIT 1
            ) c ON true
            ORDER BY m.fecha,m.hora_movimiento,c.codigo_agencia,c.codigo_cdat,m.numero_comprobante
            """, Map.of("desde",desde,"hasta",hasta,"ids",ids,"tipoMovimiento",tipoMovimiento));
    }
}
