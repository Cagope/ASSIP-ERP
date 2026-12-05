package co.assip.erp.tesoreria.informes.sobrantes_faltantes;

import co.assip.erp.tesoreria.informes.sobrantes_faltantes.dto.FiltrosDTO;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public class SobrantesFaltantesInformeRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public SobrantesFaltantesInformeRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> agencias(List<Integer> agencias) {
        return jdbc.queryForList("""
            SELECT id_agencia AS "idAgencia", codigo_agencia AS "codigoAgencia",
                   nombre_agencia AS "nombreAgencia"
            FROM general.datos_agencias
            WHERE id_agencia IN (:agencias)
            ORDER BY codigo_agencia
            """, Map.of("agencias", agencias));
    }

    public List<Map<String, Object>> cajas(List<Integer> agencias) {
        return jdbc.queryForList("""
            SELECT id_caja AS "idCaja", id_agencia AS "idAgencia",
                   codigo_caja AS "codigoCaja", descripcion AS "nombreCaja"
            FROM cajas.cajas
            WHERE id_agencia IN (:agencias)
            ORDER BY id_agencia, codigo_caja
            """, Map.of("agencias", agencias));
    }

    // Una fila por movimiento; conservar novedades sin tercero identificable.
    public List<Map<String, Object>> consultar(FiltrosDTO f, List<Integer> agencias) {
        return jdbc.queryForList("""
            SELECT mc.fecha_contable, da.codigo_agencia, da.nombre_agencia,
                   c.codigo_caja, c.descripcion AS nombre_caja,
                   dp.documento AS documento_cajero,
                   CONCAT_WS(' ', dp.nombres, dp.primer_apellido,
                             dp.segundo_apellido) AS nombre_cajero,
                   mc.tipo_comprobante, mc.numero_comprobante, mc.concepto,
                   CASE WHEN mc.proceso_origen = 'SOBRANTE_CAJA'
                        THEN mc.valor ELSE 0 END AS sobrante,
                   CASE WHEN mc.proceso_origen = 'FALTANTE_CAJA'
                        THEN mc.valor ELSE 0 END AS faltante,
                   mc.estado, u.username AS usuario_registro,
                   u.nombre_completo AS funcionario_registro,
                   mc.fecha_creacion AS fecha_registro, mc.proceso_origen
            FROM cajas.movimientos_caja mc
            JOIN cajas.cajas c ON c.id_caja = mc.id_caja
            JOIN general.datos_agencias da ON da.id_agencia = c.id_agencia
            LEFT JOIN LATERAL (
                SELECT CASE WHEN COUNT(DISTINCT ac.id_datos_personal) = 1
                            THEN MIN(ac.id_datos_personal) END AS id_datos_personal
                FROM contabilidad.auxiliares_contables ac
                WHERE ac.id_agencia = c.id_agencia
                  AND ac.id_catalogo_cuenta = c.id_catalogo_cuenta_caja
                  AND ac.tipo_comprobante = mc.tipo_comprobante
                  AND ac.numero_comprobante = mc.numero_comprobante
                  AND ac.fecha_auxiliar = mc.fecha_contable
            ) tercero ON TRUE
            LEFT JOIN hoja_vida.datos_personales dp
                ON dp.id_datos_personal = tercero.id_datos_personal
            LEFT JOIN seguridad.usuarios u ON u.id_usuario = mc.fk_seguridad_creacion
            WHERE c.id_agencia IN (:agencias)
              AND mc.modulo_origen = 'TESORERIA'
              AND mc.proceso_origen IN ('SOBRANTE_CAJA', 'FALTANTE_CAJA')
              AND mc.estado = 'REGISTRADO'
              AND mc.fecha_contable BETWEEN :inicio AND :fin
              AND (:caja = 0 OR c.id_caja = :caja)
              AND (:cajero = '' OR dp.documento = :cajero)
              AND (:tipo = 'TODOS' OR mc.proceso_origen = :tipo)
            ORDER BY mc.fecha_contable, da.codigo_agencia,
                     c.codigo_caja, mc.id_movimiento_caja
            """, Map.of("agencias", agencias, "inicio", f.fechaInicial(),
                "fin", f.fechaFinal(), "caja", f.caja() == null ? 0L : f.caja(),
                "cajero", f.cajero() == null ? "" : f.cajero().trim(),
                "tipo", f.tipo() == null ? "TODOS" : f.tipo()));
    }
}
