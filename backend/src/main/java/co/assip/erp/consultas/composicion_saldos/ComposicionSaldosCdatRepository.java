package co.assip.erp.consultas.composicion_saldos;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class ComposicionSaldosCdatRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> consultar(LocalDate corte, List<Integer> agencias) {
        var params = Map.of("corte", corte, "agencias", agencias);
        boolean actual = corte.equals(LocalDate.now());
        // No sustituir un corte histórico por saldos actuales.
        if (!actual) {
            Long cierres = jdbc.queryForObject("""
                SELECT COUNT(DISTINCT id_agencia) FROM cdat.cierres_mensuales_cdats WHERE fecha_corte = :corte AND estado = 'GENERADO' AND id_agencia IN (:agencias)
                """, params, Long.class);
            if (cierres == null || cierres < agencias.size()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "No existe cierre completo de CDAT para la fecha solicitada");
            }
        }
        String fuente = actual ? """
            SELECT id_datos_personal, id_agencia, saldo_actual_cdat AS saldo FROM cdat.cuentas_cdats WHERE id_agencia IN (:agencias) AND saldo_actual_cdat > 0
            """ : """
            SELECT m.id_datos_personal, d.id_agencia, d.saldo_actual_cdat AS saldo FROM cdat.cierres_mensuales_cdats_detalle d JOIN cdat.cierres_mensuales_cdats c USING (id_cierre_mensual_cdat) JOIN cdat.cuentas_cdats m ON m.id_cuenta_cdat = d.id_cuenta_cdat WHERE c.fecha_corte = :corte AND c.estado = 'GENERADO' AND d.id_agencia IN (:agencias) AND d.saldo_actual_cdat > 0
            """;
        return jdbc.queryForList("""
            SELECT id_datos_personal, 'CDAT' AS codigo,
                   STRING_AGG(DISTINCT a.codigo_agencia, ', ' ORDER BY a.codigo_agencia) AS codigo_agencia,
                   STRING_AGG(DISTINCT a.nombre_agencia, ', ' ORDER BY a.nombre_agencia) AS nombre_agencia,
                   SUM(saldo) AS saldo, COUNT(*) AS productos
            FROM (
            """ + fuente + """
            ) productos
            JOIN general.datos_agencias a ON a.id_agencia = productos.id_agencia
            GROUP BY id_datos_personal
            ORDER BY id_datos_personal
            """, params);
    }
}
