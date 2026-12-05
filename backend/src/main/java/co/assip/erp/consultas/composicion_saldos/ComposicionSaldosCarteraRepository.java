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
public class ComposicionSaldosCarteraRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> consultar(LocalDate corte, List<Integer> agencias) {
        var params = Map.of("corte", corte, "agencias", agencias);
        boolean actual = corte.equals(LocalDate.now());
        // No sustituir un corte histórico por saldos actuales.
        if (!actual) {
            Long cierres = jdbc.queryForObject("""
                SELECT COUNT(*) FROM cartera.cierres_cartera WHERE fecha_corte = :corte AND estado_cierre = 'C'
                """, params, Long.class);
            if (cierres == null || cierres < 1) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "No existe cierre completo de CARTERA para la fecha solicitada");
            }
        }
        String fuente = actual ? """
            SELECT id_datos_personal, id_agencia, saldo_actual AS saldo FROM cartera.vw_cartera_creditos_total WHERE id_agencia IN (:agencias) AND saldo_actual > 0
            """ : """
            SELECT d.id_datos_personal, d.id_agencia, d.saldo_actual AS saldo FROM cartera.cierres_cartera_creditos d JOIN cartera.cierres_cartera c USING (id_cierre_cartera) WHERE c.fecha_corte = :corte AND c.estado_cierre = 'C' AND d.id_agencia IN (:agencias) AND d.saldo_actual > 0
            """;
        return jdbc.queryForList("""
            SELECT id_datos_personal, 'CARTERA' AS codigo,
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
