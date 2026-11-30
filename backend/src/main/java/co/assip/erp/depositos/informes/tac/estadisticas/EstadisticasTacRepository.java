package co.assip.erp.depositos.informes.tac.estadisticas;
import co.assip.erp.depositos.informes.tac.estadisticas.dto.*;
import java.util.*;
import java.time.*;
import java.math.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
@Repository
@RequiredArgsConstructor
public class EstadisticasTacRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<EstadisticasTacAgenciaDTO> agencias() {
        return jdbc.query("""
            SELECT id_agencia, TRIM(codigo_agencia), TRIM(nombre_agencia)
            FROM general.datos_agencias
            WHERE LPAD(TRIM(CAST(codigo_agencia AS TEXT)),2,'0') <> '00'
            ORDER BY codigo_agencia
            """, Map.of(), (r,n)->new EstadisticasTacAgenciaDTO(r.getInt(1),r.getString(2),r.getString(3)));
    }
    public List<EstadisticasTacDetalleDTO> consultar(List<Integer> ids, LocalDate corte) {
        return jdbc.query("""
            WITH saldos AS (
                SELECT c.id_cuenta_ahorro, COALESCE(SUM(COALESCE(e.valor_credito,0)-COALESCE(e.valor_debito,0)),0) saldo, MAX(e.fecha_movimiento)::date ultimo
                FROM depositos.cuentas_ahorro c
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro=c.id_forma_ahorro
                LEFT JOIN depositos.extractos_cuentas_ahorros e ON e.id_cuenta_ahorro=c.id_cuenta_ahorro AND e.fecha_movimiento < :fin
                WHERE TRIM(f.codigo_forma)='07' AND c.id_agencia IN (:ids)
                  AND TRIM(c.estado_cuenta_cuenta)='A' AND c.fecha_apertura_cuenta < :fin
                GROUP BY c.id_cuenta_ahorro
            )
            SELECT TRIM(a.codigo_agencia), TRIM(c.codigo_cuenta), p.documento, p.nombre,
                   TRIM(c.estado_cuenta_cuenta), c.plazo_cuenta, s.saldo, p.direccion, p.telefono, p.correo, c.fecha_apertura_cuenta, c.fecha_final_cuenta, c.cuota_mensual_cuenta, s.ultimo
            FROM saldos s
            JOIN depositos.cuentas_ahorro c ON c.id_cuenta_ahorro=s.id_cuenta_ahorro
            JOIN general.datos_agencias a ON a.id_agencia=c.id_agencia
            LEFT JOIN LATERAL (
                SELECT TRIM(documento) documento,
                    CASE WHEN tipo_persona='2' THEN TRIM(nombres)
                         ELSE TRIM(CONCAT_WS(' ',primer_apellido,segundo_apellido,nombres)) END nombre, direccion_residencia direccion, celular_uno telefono, correo_personal correo
                FROM reporting.vw_hoja_vida_general_total_reciente
                WHERE id_datos_personal=c.id_datos_personal
                ORDER BY documento, nombre, direccion, telefono, correo LIMIT 1
            ) p ON TRUE
            ORDER BY a.codigo_agencia,c.codigo_cuenta
            """, Map.of("ids",ids,"fin",corte.plusDays(1)), (r,n)-> {
                Integer plazo=(Integer)r.getObject(6);
                if(plazo==null || plazo<=0 || r.getString(3)==null)
                    throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Cuenta TAC con plazo o titular inválido: "+r.getString(2));
                BigDecimal saldo=r.getBigDecimal(7);
                LocalDate inicio=r.getObject(11, LocalDate.class);
                LocalDate fin=r.getObject(12, LocalDate.class);
                BigDecimal cuota=r.getBigDecimal(13);
                Long pagadas=cuota!=null && cuota.signum()>0 ? saldo.divide(cuota,0,RoundingMode.FLOOR).longValueExact() : null;
                Long esperadas=inicio==null ? null : Math.floorDiv(java.time.temporal.ChronoUnit.DAYS.between(inicio,corte),30);
                return new EstadisticasTacDetalleDTO(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),plazo,plazo<=12?saldo:BigDecimal.ZERO,plazo>12?saldo:BigDecimal.ZERO,r.getString(8),r.getString(9),r.getString(10),inicio,fin,cuota,pagadas,esperadas, pagadas==null || esperadas==null ? null : Math.max(0L,esperadas-pagadas), pagadas==null || esperadas==null ? null : cuota.multiply(BigDecimal.valueOf(esperadas)).subtract(saldo).max(BigDecimal.ZERO), r.getObject(14,LocalDate.class));
            });
    }
}
