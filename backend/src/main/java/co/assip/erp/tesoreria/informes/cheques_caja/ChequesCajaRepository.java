package co.assip.erp.tesoreria.informes.cheques_caja;

import co.assip.erp.tesoreria.informes.cheques_caja.dto.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.time.LocalDate;

@Repository
public class ChequesCajaRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public ChequesCajaRepository(NamedParameterJdbcTemplate jdbc) {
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

    public List<Map<String, Object>> cajas(List<Integer> agencias) {
        return jdbc.queryForList("""
            SELECT c.id_caja AS "idCaja", c.id_agencia AS "idAgencia",
                   TRIM(a.codigo_agencia) AS "codigoAgencia", c.codigo_caja AS "codigoCaja",
                   c.descripcion AS "nombreCaja"
            FROM cajas.cajas c JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
            WHERE c.id_agencia IN (:agencias) ORDER BY a.codigo_agencia, c.codigo_caja
            """, Map.of("agencias", agencias));
    }

    public List<Map<String, Object>> bancos() {
        return jdbc.queryForList("""
            SELECT codigo_banco AS "codigoBanco", nombre_banco AS "nombreBanco"
            FROM tesoreria.bancos ORDER BY nombre_banco
            """, Map.of());
    }

    public List<ChequesCajaItemDTO> consultar(int agencia, long caja, int banco, String estado, List<Integer> agencias) {
        return jdbc.query("""
            SELECT TRIM(a.codigo_agencia) AS codigo_agencia, a.nombre_agencia,
                   cj.codigo_caja, cj.descripcion AS nombre_caja, cj.tipo_caja,
                   ch.codigo_banco, b.nombre_banco, TRIM(ch.numero_cheque) AS numero_cheque,
                   ch.fecha_recibido, COALESCE(ch.fecha_consignacion, CURRENT_DATE) - ch.fecha_recibido AS dias_en_caja,
                   ch.valor_cheque, ch.estado_cheque, ch.fecha_estado, ch.modulo_origen, ch.proceso_origen,
                   TRIM(ch.codigo_referencia) AS referencia, ca.documento AS documento_titular,
                   ca.nombre_completo AS nombre_titular, ca.nombre_forma_ahorro,
                   TRIM(ch.numero_documento) AS documento_soporte, mc.tipo_comprobante, mc.numero_comprobante,
                   mc.concepto, ch.fecha_consignacion, ch.numero_consignacion, ch.fecha_confirmacion, ch.observacion
            FROM cajas.cheques_recibidos ch
            JOIN cajas.cajas cj ON cj.id_caja = ch.id_caja
            JOIN general.datos_agencias a ON a.id_agencia = cj.id_agencia
            LEFT JOIN tesoreria.bancos b ON b.codigo_banco = ch.codigo_banco
            LEFT JOIN cajas.movimientos_caja mc ON mc.id_movimiento_caja = ch.id_movimiento_caja
            LEFT JOIN depositos.vw_depositos_cuentas_ahorro_total ca
                ON ch.tabla_origen = 'depositos.cuentas_ahorro' AND ca.id_cuenta_ahorro = ch.id_origen
            WHERE cj.id_agencia IN (:agencias)
              AND (:agencia = 0 OR cj.id_agencia = :agencia)
              AND (:caja = 0 OR cj.id_caja = :caja)
              AND (:banco = 0 OR ch.codigo_banco = :banco)
              AND (:estado = 'TODOS' OR ch.estado_cheque = :estado)
            ORDER BY a.codigo_agencia, cj.codigo_caja, ch.fecha_recibido, ch.id_cheque_recibido
            """, Map.of("agencias", agencias, "agencia", agencia, "caja", caja, "banco", banco, "estado", estado),
            (rs, row) -> new ChequesCajaItemDTO(
                rs.getString("codigo_agencia"),
                rs.getString("nombre_agencia"),
                rs.getString("codigo_caja"),
                rs.getString("nombre_caja"),
                rs.getString("tipo_caja"),
                rs.getObject("codigo_banco", Integer.class),
                rs.getString("nombre_banco"),
                rs.getString("numero_cheque"),
                rs.getObject("fecha_recibido", LocalDate.class),
                rs.getObject("dias_en_caja", Integer.class),
                rs.getBigDecimal("valor_cheque"),
                rs.getString("estado_cheque"),
                rs.getObject("fecha_estado", LocalDate.class),
                rs.getString("modulo_origen"),
                rs.getString("proceso_origen"),
                rs.getString("referencia"),
                rs.getString("documento_titular"),
                rs.getString("nombre_titular"),
                rs.getString("nombre_forma_ahorro"),
                rs.getString("documento_soporte"),
                rs.getString("tipo_comprobante"),
                rs.getString("numero_comprobante"),
                rs.getString("concepto"),
                rs.getObject("fecha_consignacion", LocalDate.class),
                rs.getString("numero_consignacion"),
                rs.getObject("fecha_confirmacion", LocalDate.class),
                rs.getString("observacion")));
    }
}
