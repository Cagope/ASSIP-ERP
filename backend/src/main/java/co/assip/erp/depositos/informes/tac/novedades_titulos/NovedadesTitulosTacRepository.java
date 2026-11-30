package co.assip.erp.depositos.informes.tac.novedades_titulos;
import co.assip.erp.depositos.informes.tac.novedades_titulos.dto.*;
import java.util.*;
import java.time.*;
import java.math.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
@Repository
@RequiredArgsConstructor
public class NovedadesTitulosTacRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<NovedadesTitulosTacAgenciaDTO> agencias() {
        return jdbc.query("""
            SELECT id_agencia, TRIM(codigo_agencia), TRIM(nombre_agencia)
            FROM general.datos_agencias
            WHERE LPAD(TRIM(CAST(codigo_agencia AS TEXT)),2,'0') <> '00'
            ORDER BY codigo_agencia
            """, Map.of(), (r,n)->new NovedadesTitulosTacAgenciaDTO(r.getInt(1),r.getString(2),r.getString(3)));
    }
    public List<NovedadesTitulosTacDetalleDTO> consultar(List<Integer> ids, LocalDate inicio, LocalDate fin, String tipo) {
        return jdbc.query("""
            SELECT TRIM(a.codigo_agencia), TRIM(c.codigo_cuenta), p.documento, p.nombre,
                   TRIM(c.estado_cuenta_cuenta), c.plazo_cuenta, COALESCE(c.saldo_actual_cuenta,0),
                   c.fecha_apertura_cuenta, c.fecha_final_cuenta,
                   CASE WHEN TRIM(c.estado_cuenta_cuenta)='C' THEN c.fecha_estado_cuenta END
            FROM depositos.cuentas_ahorro c
            JOIN depositos.formas_ahorro f ON f.id_forma_ahorro=c.id_forma_ahorro
            JOIN general.datos_agencias a ON a.id_agencia=c.id_agencia
            LEFT JOIN LATERAL (
                SELECT TRIM(documento) documento,
                    CASE WHEN tipo_persona='2' THEN TRIM(nombres)
                         ELSE TRIM(CONCAT_WS(' ',primer_apellido,segundo_apellido,nombres)) END nombre
                FROM reporting.vw_hoja_vida_general_total_reciente
                WHERE id_datos_personal=c.id_datos_personal
                ORDER BY documento, nombre LIMIT 1
            ) p ON TRUE
            WHERE TRIM(f.codigo_forma)='07' AND c.id_agencia IN (:ids)
              AND ((:tipo='NUEVOS' AND TRIM(c.estado_cuenta_cuenta)='A' AND c.fecha_apertura_cuenta BETWEEN :inicio AND :fin)
                OR (:tipo='A VENCER' AND TRIM(c.estado_cuenta_cuenta)='A' AND c.fecha_final_cuenta BETWEEN :inicio AND :fin)
                OR (:tipo='RETIRADOS' AND TRIM(c.estado_cuenta_cuenta)='C' AND c.fecha_estado_cuenta BETWEEN :inicio AND :fin))
            ORDER BY a.codigo_agencia,c.codigo_cuenta
            """, Map.of("ids",ids,"inicio",inicio,"fin",fin,"tipo",tipo), (r,n)-> {
                Integer plazo=(Integer)r.getObject(6);
                if(plazo==null || plazo<=0 || r.getString(3)==null)
                    throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Cuenta TAC con plazo o titular inválido: "+r.getString(2));
                BigDecimal saldo=r.getBigDecimal(7);
                return new NovedadesTitulosTacDetalleDTO(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),plazo,plazo<=12?saldo:BigDecimal.ZERO,plazo>12?saldo:BigDecimal.ZERO,r.getObject(8,LocalDate.class),r.getObject(9,LocalDate.class),r.getObject(10,LocalDate.class));
            });
    }
}
