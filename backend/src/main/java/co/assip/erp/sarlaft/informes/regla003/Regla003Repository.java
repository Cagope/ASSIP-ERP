package co.assip.erp.sarlaft.informes.regla003;

import co.assip.erp.sarlaft.informes.regla003.dto.InformeRegla003DTO;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Regla 003: cuentas de ahorro escolar (forma 03) con saldo positivo
 * cuyos titulares naturales tienen más de 14 años a la fecha de corte.
 *
 * El saldo histórico se calcula con extractos de Depósitos, sin filtrar
 * por estado actual de la cuenta.
 */
@Repository
public class Regla003Repository {

    private static final int EDAD_LIMITE = 14;

    private final NamedParameterJdbcTemplate jdbc;

    public Regla003Repository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<InformeRegla003DTO> informeRegla003(LocalDate fechaCorte) {
        String sql = """
            WITH saldos AS (
                SELECT
                    c.id_cuenta_ahorro,
                    COALESCE(SUM(e.valor_credito), 0)
                        - COALESCE(SUM(e.valor_debito), 0) AS saldo_corte
                FROM depositos.cuentas_ahorro c
                INNER JOIN depositos.formas_ahorro fa
                    ON fa.id_forma_ahorro = c.id_forma_ahorro
                LEFT JOIN depositos.extractos_cuentas_ahorros e
                    ON e.id_cuenta_ahorro = c.id_cuenta_ahorro
                   AND e.fecha_movimiento < (CAST(:fechaCorte AS date) + INTERVAL '1 day')
                WHERE fa.codigo_forma = '03'
                  AND c.fecha_apertura_cuenta <= CAST(:fechaCorte AS date)
                GROUP BY c.id_cuenta_ahorro
            )
            SELECT
                d.id_datos_personal,
                d.documento,
                d.tipo_documento,
                hv.nombre_tipo_documento,
                d.nombre_completo,
                hv.nombre_zona,
                hv.nombre_sub_zona,
                hv.telefono,
                hv.celular_uno,
                hv.celular_dos,
                hv.correo_personal,
                hv.recibe_llamadas,
                hv.recibe_msm,
                hv.recibe_emails,
                hv.recibe_cartas,
                hv.recibe_redes_sociales,
                s.saldo_corte AS saldo_aportes,
                d.fecha_apertura_cuenta,
                EXTRACT(
                    YEAR FROM AGE(CAST(:fechaCorte AS date), hv.fecha_nacimiento)
                )::int AS edad
            FROM depositos.vw_depositos_cuentas_ahorro_total d
            INNER JOIN saldos s
                ON s.id_cuenta_ahorro = d.id_cuenta_ahorro
            LEFT JOIN reporting.vw_hoja_vida_general_total_reciente hv
                ON hv.id_datos_personal = d.id_datos_personal
            WHERE CAST(hv.tipo_persona AS text) = '1'
              AND s.saldo_corte > 0
              AND hv.fecha_nacimiento IS NOT NULL
              AND EXTRACT(
                  YEAR FROM AGE(CAST(:fechaCorte AS date), hv.fecha_nacimiento)
              ) > :edadLimite
            ORDER BY hv.nombre_zona, hv.nombre_sub_zona, d.nombre_completo
            """;

        Map<String, Object> parametros = new HashMap<>();
        parametros.put("fechaCorte", fechaCorte);
        parametros.put("edadLimite", EDAD_LIMITE);

        List<Map<String, Object>> rows = jdbc.queryForList(sql, parametros);
        List<InformeRegla003DTO> lista = new ArrayList<>();

        for (Map<String, Object> row : rows) {
            InformeRegla003DTO dto = new InformeRegla003DTO();

            dto.idDatosPersonal = row.get("id_datos_personal") == null
                    ? null : ((Number) row.get("id_datos_personal")).longValue();
            dto.documento = (String) row.get("documento");
            dto.tipoDocumento = (String) row.get("tipo_documento");
            dto.nombreTipoDocumento = (String) row.get("nombre_tipo_documento");
            dto.nombreCompleto = (String) row.get("nombre_completo");
            dto.nombreZona = (String) row.get("nombre_zona");
            dto.nombreSubZona = (String) row.get("nombre_sub_zona");
            dto.telefono = (String) row.get("telefono");
            dto.celularUno = (String) row.get("celular_uno");
            dto.celularDos = (String) row.get("celular_dos");
            dto.correoPersonal = (String) row.get("correo_personal");
            dto.recibeLlamadas = (Boolean) row.get("recibe_llamadas");
            dto.recibeMsm = (Boolean) row.get("recibe_msm");
            dto.recibeEmails = (Boolean) row.get("recibe_emails");
            dto.recibeCartas = (Boolean) row.get("recibe_cartas");
            dto.recibeRedesSociales = (Boolean) row.get("recibe_redes_sociales");
            dto.saldoAportes = row.get("saldo_aportes") == null
                    ? 0.0 : ((Number) row.get("saldo_aportes")).doubleValue();
            dto.fechaAperturaCuenta = row.get("fecha_apertura_cuenta") == null
                    ? null : row.get("fecha_apertura_cuenta").toString();
            dto.edad = row.get("edad") == null
                    ? null : ((Number) row.get("edad")).intValue();
            dto.motivo = "Forma 03 prohibida para mayores de " + EDAD_LIMITE
                    + " años. (Edad: " + dto.edad + ")";
            lista.add(dto);
        }

        return lista;
    }
}
