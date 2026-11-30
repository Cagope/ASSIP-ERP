package co.assip.erp.depositos.informes.tac.saldos;
import co.assip.erp.depositos.informes.tac.saldos.dto.*;
import java.util.*;
import java.time.*;
import java.math.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
@Repository
@RequiredArgsConstructor
public class SaldosTacRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<SaldosTacAgenciaDTO> agencias() {
        return jdbc.query("""
            SELECT id_agencia, TRIM(codigo_agencia), TRIM(nombre_agencia)
            FROM general.datos_agencias
            WHERE LPAD(TRIM(CAST(codigo_agencia AS TEXT)),2,'0') <> '00'
            ORDER BY codigo_agencia
            """, Map.of(), (r,n)->new SaldosTacAgenciaDTO(r.getInt(1),r.getString(2),r.getString(3)));
    }
    public List<SaldosTacDetalleDTO> consultar(List<Integer> ids, LocalDate corte) {
        return jdbc.query("""
            WITH saldos AS (
                SELECT c.id_cuenta_ahorro, SUM(COALESCE(e.valor_credito,0)-COALESCE(e.valor_debito,0)) saldo
                FROM depositos.cuentas_ahorro c
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro=c.id_forma_ahorro
                JOIN depositos.extractos_cuentas_ahorros e ON e.id_cuenta_ahorro=c.id_cuenta_ahorro
                WHERE TRIM(f.codigo_forma)='07' AND c.id_agencia IN (:ids)
                  AND e.fecha_movimiento < :fin
                GROUP BY c.id_cuenta_ahorro
                HAVING SUM(COALESCE(e.valor_credito,0)-COALESCE(e.valor_debito,0))<>0
            )
            SELECT TRIM(a.codigo_agencia), TRIM(c.codigo_cuenta), p.documento, p.nombre,
                   TRIM(c.estado_cuenta_cuenta), c.plazo_cuenta, s.saldo
            FROM saldos s
            JOIN depositos.cuentas_ahorro c ON c.id_cuenta_ahorro=s.id_cuenta_ahorro
            JOIN general.datos_agencias a ON a.id_agencia=c.id_agencia
            LEFT JOIN LATERAL (
                SELECT TRIM(documento) documento,
                    CASE WHEN tipo_persona='2' THEN TRIM(nombres)
                         ELSE TRIM(CONCAT_WS(' ',primer_apellido,segundo_apellido,nombres)) END nombre
                FROM reporting.vw_hoja_vida_general_total_reciente
                WHERE id_datos_personal=c.id_datos_personal
                ORDER BY documento, nombre LIMIT 1
            ) p ON TRUE
            ORDER BY a.codigo_agencia,c.codigo_cuenta
            """, Map.of("ids",ids,"fin",corte.plusDays(1)), (r,n)-> {
                Integer plazo=(Integer)r.getObject(6);
                if(plazo==null || plazo<=0 || r.getString(3)==null)
                    throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Cuenta TAC con plazo o titular inválido: "+r.getString(2));
                BigDecimal saldo=r.getBigDecimal(7);
                return new SaldosTacDetalleDTO(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),plazo,plazo<=12?saldo:BigDecimal.ZERO,plazo>12?saldo:BigDecimal.ZERO);
            });
    }
}
