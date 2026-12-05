package co.assip.erp.tesoreria.informes.limites_efectivo;

import co.assip.erp.tesoreria.informes.limites_efectivo.dto.LimitesEfectivoFiltrosDTO;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Map;

@Repository
public class LimitesEfectivoRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public LimitesEfectivoRepository(NamedParameterJdbcTemplate jdbc) {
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

    // Una provisión por caja; los traslados internos no alteran el efectivo total.
    public List<Map<String, Object>> consultar(
            LimitesEfectivoFiltrosDTO f, List<Integer> agencias) {
        return jdbc.queryForList("""
            SELECT da.codigo_agencia, da.nombre_agencia,
                   c.codigo_caja, c.descripcion AS nombre_caja, c.tipo_caja,
                   p.fecha_contable, COALESCE(p.estado, 'SIN PROVISION') AS estado_provision,
                   p.efectivo_inicio,
                   COALESCE(m.ingresos, 0) AS ingresos,
                   COALESCE(m.egresos, 0) AS egresos,
                   CASE WHEN p.estado = 'ABIERTA' THEN
                       p.efectivo_inicio + COALESCE(m.ingresos, 0) - COALESCE(m.egresos, 0)
                       WHEN p.estado = 'CERRADA' THEN p.efectivo_fin END AS efectivo_total,
                   CASE WHEN p.estado IN ('ABIERTA', 'CERRADA') AND c.tipo_caja = 'OPERATIVA' THEN
                       COALESCE(v.entradas, 0) - COALESCE(v.salidas, 0)
                       + COALESCE(m.ingresos, 0) - COALESCE(m.egresos, 0)
                   END AS saldo_ventanilla,
                   c.fondo_sugerido_ventanilla, c.limite_maximo_ventanilla,
                   c.saldo_minimo_caja, c.saldo_maximo_caja,
                   (SELECT COUNT(*) FROM cajas.provisiones_diarias anterior
                    WHERE anterior.id_caja = c.id_caja AND anterior.estado = 'ABIERTA'
                      AND anterior.fecha_contable < COALESCE(p.fecha_contable, :fecha))
                      AS provisiones_anteriores
            FROM cajas.cajas c
            JOIN general.datos_agencias da ON da.id_agencia = c.id_agencia
            LEFT JOIN LATERAL (
                SELECT pr.* FROM cajas.provisiones_diarias pr
                WHERE pr.id_caja = c.id_caja
                  AND (:modalidad = 'ULTIMA' OR pr.fecha_contable = :fecha)
                ORDER BY pr.fecha_contable DESC, pr.id_provision DESC
                LIMIT 1
            ) p ON TRUE
            LEFT JOIN LATERAL (
                SELECT SUM(CASE WHEN naturaleza = 'INGRESO' THEN valor ELSE 0 END) AS ingresos,
                       SUM(CASE WHEN naturaleza = 'EGRESO' THEN valor ELSE 0 END) AS egresos
                FROM cajas.movimientos_caja
                WHERE id_provision = p.id_provision
                  AND estado = 'REGISTRADO' AND medio_pago = 'EFECTIVO'
            ) m ON TRUE
            LEFT JOIN LATERAL (
                SELECT SUM(valor_entrada) AS entradas, SUM(valor_salida) AS salidas
                FROM cajas.movimientos_ventanilla
                WHERE id_provision = p.id_provision
            ) v ON TRUE
            WHERE c.activa = TRUE AND c.permite_efectivo = TRUE
              AND c.id_agencia IN (:agencias)
              AND (:tipo = 'TODAS' OR c.tipo_caja = :tipo)
            ORDER BY da.codigo_agencia, c.codigo_caja
            """, Map.of("agencias", agencias, "modalidad", f.modalidad(),
                "fecha", f.fecha(), "tipo", f.tipoCaja()));
    }
}
