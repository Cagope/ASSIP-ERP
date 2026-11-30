package co.assip.erp.contabilidad.informes.libro_registro_social;
import co.assip.erp.contabilidad.informes.libro_registro_social.dto.*;
import java.util.*;
import java.time.*;
import java.math.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
@Repository
@RequiredArgsConstructor
public class LibroRegistroSocialRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public List<LibroRegistroSocialAgenciaDTO> agencias() {
        return jdbc.query("SELECT id_agencia, TRIM(codigo_agencia), nombre_agencia FROM general.datos_agencias WHERE TRIM(codigo_agencia)<>'00' ORDER BY codigo_agencia", Map.of(), (r,n)->new LibroRegistroSocialAgenciaDTO(r.getInt(1),r.getString(2),r.getString(3)));
    }
    public List<LibroRegistroSocialPeriodoDTO> periodos() {
        return jdbc.query("SELECT DISTINCT fecha_cierre FROM depositos.cierres_mensuales WHERE estado_cierre='C' AND EXTRACT(MONTH FROM fecha_cierre)=12 AND EXTRACT(DAY FROM fecha_cierre)=31 ORDER BY fecha_cierre DESC",Map.of(),(r,n)->new LibroRegistroSocialPeriodoDTO(r.getDate(1).toLocalDate().getYear(),r.getDate(1).toLocalDate()));
    }
    public List<LibroRegistroSocialDetalleDTO> consultar(List<Integer> ids, LocalDate corte) {
        return jdbc.query("""
            WITH cierre AS (
                SELECT d.id_cuenta_ahorro, d.id_agencia, d.saldo_cierre saldo, NULL::date retiro
                FROM depositos.cierres_mensuales_detalle d
                JOIN depositos.cierres_mensuales c ON c.id_cierre_mensual=d.id_cierre_mensual
                WHERE c.estado_cierre='C' AND c.fecha_cierre=:corte AND TRIM(d.codigo_forma)='01'
                  AND d.id_agencia IN (:ids) AND d.saldo_cierre<>0
            ), movimientos AS (
                SELECT c.id_cuenta_ahorro,c.id_agencia,
                    COALESCE(c.saldo_inicial_cuenta,0)+SUM(COALESCE(e.valor_credito,0)-COALESCE(e.valor_debito,0)) saldo,
                    MAX(e.fecha_movimiento)::date retiro,
                    (ARRAY_AGG(TRIM(e.tipo_movimiento) ORDER BY e.fecha_movimiento DESC,e.hora_movimiento DESC NULLS LAST,e.id_extracto_cuenta_ahorro DESC))[1] tipo
                FROM depositos.cuentas_ahorro c
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro=c.id_forma_ahorro
                JOIN depositos.extractos_cuentas_ahorros e ON e.id_cuenta_ahorro=c.id_cuenta_ahorro
                WHERE TRIM(f.codigo_forma)='01' AND c.id_agencia IN (:ids) AND e.fecha_movimiento<:fin
                GROUP BY c.id_cuenta_ahorro,c.id_agencia,c.saldo_inicial_cuenta
            ), libro AS (
                SELECT * FROM cierre
                UNION ALL
                SELECT m.id_cuenta_ahorro,m.id_agencia,m.saldo,m.retiro FROM movimientos m
                WHERE m.saldo=0 AND m.retiro>=:inicio AND m.tipo IS DISTINCT FROM '778'
                  AND NOT EXISTS (SELECT 1 FROM cierre x WHERE x.id_cuenta_ahorro=m.id_cuenta_ahorro)
            )
            SELECT l.id_cuenta_ahorro,TRIM(a.codigo_agencia),TRIM(c.codigo_cuenta),p.documento,p.nombre,p.direccion,
                   c.fecha_apertura_cuenta,l.retiro,l.saldo
            FROM libro l
            JOIN depositos.cuentas_ahorro c ON c.id_cuenta_ahorro=l.id_cuenta_ahorro
            JOIN general.datos_agencias a ON a.id_agencia=l.id_agencia
            LEFT JOIN LATERAL (
                SELECT TRIM(documento) documento, CASE WHEN tipo_persona='2' THEN TRIM(nombres)
                    ELSE TRIM(CONCAT_WS(' ',primer_apellido,segundo_apellido,nombres)) END nombre,
                    direccion_residencia direccion
                FROM reporting.vw_hoja_vida_general_total_reciente WHERE id_datos_personal=c.id_datos_personal
                ORDER BY documento,nombre,direccion LIMIT 1
            ) p ON TRUE
            ORDER BY p.nombre,p.documento,a.codigo_agencia,c.codigo_cuenta
            """,Map.of("ids",ids,"corte",corte,"fin",corte.plusDays(1),"inicio",corte.withDayOfYear(1)),(r,n)->{
                if(r.getString(4)==null || r.getString(5)==null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Titular no identificado: "+r.getString(3));
                return new LibroRegistroSocialDetalleDTO(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getObject(7,LocalDate.class),r.getObject(8,LocalDate.class),r.getBigDecimal(9));
            });
    }
}
