package co.assip.erp.depositos.informes.certificado_saldos;

import co.assip.erp.depositos.informes.certificado_saldos.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class CertificadoSaldosRepository {
    private final NamedParameterJdbcTemplate jdbc;

    private Map<String, Object> parametros(String documento, LocalDate corte, List<Integer> ids) {
        if (ids == null || ids.isEmpty()) throw new IllegalArgumentException("Seleccione agencias");
        return Map.of("documento", documento.trim(), "corte", corte,
                "inicio", corte.withDayOfYear(1), "fin", corte.plusDays(1), "ids", ids);
    }

    public List<LocalDate> periodos(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        return jdbc.query("""
            SELECT DISTINCT d.fecha_cierre
            FROM depositos.cierres_mensuales d
            JOIN cartera.cierres_cartera c ON c.fecha_corte=d.fecha_cierre AND c.estado_cierre='C'
            WHERE d.estado_cierre='C'
              AND (SELECT COUNT(DISTINCT cd.id_agencia)
                   FROM cdat.cierres_mensuales_cdats cd
                   WHERE cd.fecha_corte=d.fecha_cierre AND cd.estado='GENERADO'
                     AND cd.id_agencia IN (:ids))=:cantidad
            ORDER BY d.fecha_cierre DESC
            """, Map.of("ids", ids, "cantidad", ids.stream().distinct().count()),
            (r,n) -> r.getDate(1).toLocalDate());
    }

    private List<CertificadoSaldosItemDTO> items(String sql, Map<String,Object> params) {
        return jdbc.query(sql, params, (r,n) -> new CertificadoSaldosItemDTO(
                r.getString(1), r.getString(2), r.getString(3), r.getString(4), r.getBigDecimal(5)));
    }

    public List<CertificadoSaldosItemDTO> depositos(String documento, LocalDate corte, List<Integer> ids) {
        return items("""
            SELECT TRIM(a.codigo_agencia), TRIM(d.codigo_forma), d.nombre_forma,
                   TRIM(d.codigo_cuenta), d.saldo_cierre
            FROM depositos.cierres_mensuales_detalle d
            JOIN depositos.cierres_mensuales c ON c.id_cierre_mensual=d.id_cierre_mensual
            JOIN general.datos_agencias a ON a.id_agencia=d.id_agencia
            WHERE c.fecha_cierre=:corte AND c.estado_cierre='C'
              AND TRIM(d.documento)=:documento AND d.id_agencia IN (:ids)
              AND d.estado_cuenta IN ('A','I') AND d.saldo_cierre>0
            ORDER BY 1,2,4
            """, parametros(documento,corte,ids));
    }

    public List<CertificadoSaldosItemDTO> cdats(String documento, LocalDate corte, List<Integer> ids) {
        return items("""
            SELECT TRIM(a.codigo_agencia), 'CDAT', 'CDAT', TRIM(d.codigo_cdat), d.saldo_actual_cdat
            FROM cdat.cierres_mensuales_cdats_detalle d
            JOIN cdat.cierres_mensuales_cdats c ON c.id_cierre_mensual_cdat=d.id_cierre_mensual_cdat
                 AND c.id_agencia=d.id_agencia
            JOIN general.datos_agencias a ON a.id_agencia=d.id_agencia
            WHERE c.fecha_corte=:corte AND c.estado='GENERADO'
              AND TRIM(d.documento)=:documento AND d.id_agencia IN (:ids)
              AND d.estado_cdat IN ('A','I') AND d.saldo_actual_cdat>0
            ORDER BY 1,4
            """, parametros(documento,corte,ids));
    }

    public List<CertificadoSaldosItemDTO> cartera(String documento, LocalDate corte, List<Integer> ids) {
        return items("""
            SELECT TRIM(a.codigo_agencia), TRIM(d.codigo_linea_credito), d.nombre_linea_credito,
                   TRIM(d.pagare_cartera), d.saldo_actual
            FROM cartera.cierres_cartera_creditos d
            JOIN cartera.cierres_cartera c ON c.id_cierre_cartera=d.id_cierre_cartera
            JOIN general.datos_agencias a ON a.id_agencia=d.id_agencia
            WHERE c.fecha_corte=:corte AND c.estado_cierre='C'
              AND TRIM(d.documento)=:documento AND d.id_agencia IN (:ids)
              AND d.codigo_estado_cartera='A' AND d.saldo_actual>0
            ORDER BY 1,2,4
            """, parametros(documento,corte,ids));
    }

    public BigDecimal interesesCartera(String documento, LocalDate corte, List<Integer> ids) {
        return jdbc.queryForObject("""
            SELECT COALESCE(SUM((CASE WHEN e.estado='V' THEN -1 ELSE 1 END) *
                (COALESCE(e.valor_interes_causado,0)+COALESCE(e.valor_interes_ingreso,0)
                +COALESCE(e.valor_interes_anticipado,0)+COALESCE(e.valor_interes_mora,0))),0)
            FROM cartera.extractos_cartera e
            JOIN cartera.carteras_creditos c ON c.id_cartera_credito=e.id_cartera_credito
            WHERE c.id_agencia IN (:ids) AND e.estado IN ('A','R','V')
              AND e.fecha_pago>=:inicio AND e.fecha_pago<:fin
              AND EXISTS (SELECT 1 FROM hoja_vida.datos_personales p
                          WHERE p.id_datos_personal=c.id_datos_personal AND TRIM(p.documento)=:documento)
            """, parametros(documento,corte,ids), BigDecimal.class);
    }

    public List<CertificadoSaldosAgenciaDTO> agencias() {
        // Excluir la agencia institucional, conforme al criterio de los informes de Depósitos.
        return jdbc.query("""
            SELECT a.id_agencia, TRIM(a.codigo_agencia), TRIM(a.nombre_agencia)
            FROM general.datos_agencias a
            WHERE LPAD(TRIM(CAST(a.codigo_agencia AS TEXT)), 2, '0') <> '00'
            ORDER BY a.codigo_agencia
            """, Map.of(),
            (r,n) -> new CertificadoSaldosAgenciaDTO(r.getInt(1),r.getString(2),r.getString(3)));
    }

    public List<CertificadoSaldosAsociadoDTO> buscar(String documento, String nombres, String primero, String segundo) {
        return jdbc.query("""
            SELECT DISTINCT TRIM(documento), tipo_documento,
                CASE WHEN tipo_persona='2' THEN nombres ELSE TRIM(CONCAT_WS(' ',primer_apellido,segundo_apellido,nombres)) END AS nombre
            FROM reporting.vw_hoja_vida_general_total_reciente
            WHERE TRIM(documento) LIKE :doc AND UPPER(COALESCE(nombres,'')) LIKE :nom
              AND UPPER(COALESCE(primer_apellido,'')) LIKE :pri AND UPPER(COALESCE(segundo_apellido,'')) LIKE :seg
            ORDER BY 3,1 LIMIT 100
            """, Map.of("doc", "%"+documento.trim()+"%", "nom", "%"+nombres.trim().toUpperCase(java.util.Locale.ROOT)+"%",
                "pri", "%"+primero.trim().toUpperCase(java.util.Locale.ROOT)+"%", "seg", "%"+segundo.trim().toUpperCase(java.util.Locale.ROOT)+"%"),
            (r,n) -> new CertificadoSaldosAsociadoDTO(r.getString(1),r.getString(2),r.getString(3)));
    }

    public BigDecimal[] rendimientosDepositos(String documento, LocalDate corte, List<Integer> ids) {
        return jdbc.queryForObject("""
            SELECT COALESCE(SUM(CASE WHEN f.codigo_forma='01' AND e.tipo_movimiento IN ('005','008') THEN e.valor_credito
                 WHEN f.codigo_forma='01' AND e.tipo_movimiento='558' THEN -e.valor_debito ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN f.codigo_forma<>'01' AND e.tipo_movimiento='005' THEN e.valor_credito ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN f.codigo_forma<>'01' AND e.tipo_movimiento='556' THEN e.valor_debito ELSE 0 END),0)
            FROM depositos.extractos_cuentas_ahorros e
            JOIN depositos.cuentas_ahorro c ON c.id_cuenta_ahorro=e.id_cuenta_ahorro
            JOIN depositos.formas_ahorro f ON f.id_forma_ahorro=c.id_forma_ahorro
            WHERE c.id_agencia IN (:ids) AND e.fecha_movimiento>=:inicio AND e.fecha_movimiento<:fin
              AND EXISTS (SELECT 1 FROM reporting.vw_hoja_vida_general_total_reciente hv WHERE hv.id_datos_personal=c.id_datos_personal AND TRIM(hv.documento)=:documento)
            """, parametros(documento,corte,ids), (r,n)->new BigDecimal[]{r.getBigDecimal(1),r.getBigDecimal(2),r.getBigDecimal(3)});
    }

    public BigDecimal[] rendimientosCdat(String documento, LocalDate corte, List<Integer> ids) {
        return jdbc.queryForObject("""
            SELECT COALESCE(SUM(CASE WHEN e.tipo_movimiento='005' AND e.tipo_comprobante='XX' THEN e.valor_credito
                WHEN e.tipo_movimiento='005' AND e.modulo='11' AND e.tipo_comprobante='AC' THEN e.valor_debito ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.tipo_movimiento IN ('051','055') AND e.tipo_comprobante='XX' THEN e.valor_debito
                WHEN e.tipo_movimiento='055' AND e.modulo='11' AND e.tipo_comprobante='AC' THEN e.valor_credito ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.tipo_movimiento='056' AND e.tipo_comprobante='XX' THEN e.valor_debito
                WHEN e.tipo_movimiento='056' AND e.modulo='11' AND e.tipo_comprobante='AC' THEN e.valor_credito ELSE 0 END),0),
                COUNT(*) FILTER (WHERE e.tipo_movimiento='051' AND e.tipo_comprobante IS DISTINCT FROM 'XX')
            FROM cdat.extractos_cuentas_cdats e
            JOIN cdat.cuentas_cdats c ON c.id_cuenta_cdat=e.id_cuenta_cdat
            WHERE c.id_agencia IN (:ids) AND e.fecha_movimiento>=:inicio AND e.fecha_movimiento<:fin
              AND EXISTS (SELECT 1 FROM reporting.vw_hoja_vida_general_total_reciente hv WHERE hv.id_datos_personal=c.id_datos_personal AND TRIM(hv.documento)=:documento)
            """, parametros(documento,corte,ids), (r,n)->new BigDecimal[]{r.getBigDecimal(1),r.getBigDecimal(2),r.getBigDecimal(3),r.getBigDecimal(4)});
    }
}
