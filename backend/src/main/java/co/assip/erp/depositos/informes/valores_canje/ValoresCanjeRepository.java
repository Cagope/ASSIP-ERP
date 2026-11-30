package co.assip.erp.depositos.informes.valores_canje;

import co.assip.erp.depositos.informes.valores_canje.dto.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.time.LocalDate;

@Repository
public class ValoresCanjeRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public ValoresCanjeRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> agencias(List<Integer> agencias) {
        return jdbc.queryForList("""
            SELECT id_agencia AS "idAgencia", TRIM(codigo_agencia) AS "codigoAgencia",
                   nombre_agencia AS "nombreAgencia"
            FROM general.datos_agencias WHERE id_agencia IN (:agencias)
            ORDER BY codigo_agencia
            """, Map.of("agencias", agencias));
    }

    public List<Map<String, Object>> formas(List<Integer> agencias) {
        return jdbc.queryForList("""
            SELECT id_agencia AS "idAgencia", TRIM(codigo_forma) AS "codigoForma",
                   nombre_forma AS "nombreForma"
            FROM depositos.formas_ahorro WHERE id_agencia IN (:agencias)
            ORDER BY codigo_forma, id_agencia
            """, Map.of("agencias", agencias));
    }

    public List<ValoresCanjeItemDTO> consultar(int agencia, String forma, List<Integer> agencias) {
        return jdbc.query("""
            SELECT c.id_cuenta_ahorro, c.id_datos_personal,
                   TRIM(c.codigo_agencia) AS codigo_agencia, c.nombre_agencia,
                   TRIM(f.codigo_forma) AS codigo_forma, c.nombre_forma_ahorro,
                   TRIM(c.codigo_cuenta) AS cuenta, c.documento, c.nombre_completo,
                   c.nombre_estado, TRIM(j.numero_cheque) AS cheque, j.fecha_ingreso,
                   CURRENT_DATE - j.fecha_ingreso AS dias,
                   TRIM(j.estado_canje) AS estado_canje, j.valor_canje, j.valor_liberado,
                   j.valor_canje - j.valor_liberado AS saldo_pendiente
            FROM depositos.vw_depositos_canjes_total j
            JOIN depositos.vw_depositos_cuentas_ahorro_total c ON c.id_cuenta_ahorro = j.id_cuenta_ahorro
            JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = c.id_forma_ahorro
            WHERE j.estado_canje = 'A' AND j.valor_canje - j.valor_liberado > 0
              AND c.id_agencia IN (:agencias)
              AND (:agencia = 0 OR c.id_agencia = :agencia)
              AND (:forma = '0' OR TRIM(f.codigo_forma) = :forma)
            ORDER BY c.codigo_agencia, f.codigo_forma, c.codigo_cuenta, j.fecha_ingreso, j.id_canje_cuenta_ahorro
            """, Map.of("agencias", agencias, "agencia", agencia, "forma", forma),
            (rs, row) -> new ValoresCanjeItemDTO(
                rs.getInt("id_cuenta_ahorro"), rs.getInt("id_datos_personal"),
                rs.getString("codigo_agencia"), rs.getString("nombre_agencia"),
                rs.getString("codigo_forma"), rs.getString("nombre_forma_ahorro"),
                rs.getString("cuenta"), rs.getString("documento"), rs.getString("nombre_completo"),
                rs.getString("nombre_estado"), rs.getString("cheque"), rs.getObject("fecha_ingreso", LocalDate.class),
                rs.getObject("dias", Integer.class), rs.getString("estado_canje"),
                rs.getBigDecimal("valor_canje"), rs.getBigDecimal("valor_liberado"), rs.getBigDecimal("saldo_pendiente")));
    }
}
