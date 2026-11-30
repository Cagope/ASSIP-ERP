package co.assip.erp.sarlaft.informes.personas_desactualizadas;

import co.assip.erp.sarlaft.informes.personas_desactualizadas.dto.InformePersonasDesactualizadasDTO;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class PersonasDesactualizadasRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public PersonasDesactualizadasRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<InformePersonasDesactualizadasDTO> consultar(LocalDate fechaCorte) {
        // Misma base de cálculo histórico que AntiguedadAsociadosRepository.
        // Se consolida primero por asociado y se filtra el saldo al final.
        String sql = """
            WITH saldos_cuenta AS (
                SELECT
                    c.id_cuenta_ahorro,
                    c.id_datos_personal,
                    c.fecha_apertura_cuenta,
                    COALESCE(SUM(e.valor_credito), 0)
                        - COALESCE(SUM(e.valor_debito), 0) AS saldo
                FROM depositos.cuentas_ahorro c
                INNER JOIN depositos.formas_ahorro f
                    ON f.id_forma_ahorro = c.id_forma_ahorro
                LEFT JOIN depositos.extractos_cuentas_ahorros e
                    ON e.id_cuenta_ahorro = c.id_cuenta_ahorro
                   AND e.fecha_movimiento < CAST(:fechaCorte AS date) + INTERVAL '1 day'
                WHERE f.codigo_forma = '01'
                  AND c.fecha_apertura_cuenta <= CAST(:fechaCorte AS date)
                GROUP BY c.id_cuenta_ahorro, c.id_datos_personal, c.fecha_apertura_cuenta
            ),
            aportes AS (
                SELECT
                    id_datos_personal,
                    SUM(saldo) AS saldo_aportes,
                    MIN(fecha_apertura_cuenta) AS fecha_apertura_cuenta
                FROM saldos_cuenta
                GROUP BY id_datos_personal
                HAVING SUM(saldo) > 0
            ),
            hv_unica AS (
                SELECT DISTINCT ON (id_datos_personal)
                    *
                FROM reporting.vw_hoja_vida_general_total_reciente
                ORDER BY id_datos_personal
            )
            SELECT
                hv.id_datos_personal,
                hv.documento,
                TRIM(CONCAT_WS(' ', hv.primer_apellido, hv.segundo_apellido, hv.nombres))
                    AS nombre_completo,
                hv.fecha_actualizacion,
                hv.telefono,
                hv.celular_uno,
                hv.celular_dos,
                hv.correo_personal,
                hv.nombre_zona,
                hv.nombre_sub_zona,
                hv.recibe_llamadas,
                hv.recibe_msm,
                hv.recibe_emails,
                hv.recibe_cartas,
                hv.recibe_redes_sociales,
                a.saldo_aportes,
                a.fecha_apertura_cuenta
            FROM aportes a
            INNER JOIN hv_unica hv ON hv.id_datos_personal = a.id_datos_personal
            ORDER BY nombre_completo, hv.documento
            """;

        Map<String, Object> params = new HashMap<>();
        params.put("fechaCorte", fechaCorte);
        List<Map<String, Object>> rows = jdbc.queryForList(sql, params);
        List<InformePersonasDesactualizadasDTO> resultado = new ArrayList<>();

        for (Map<String, Object> row : rows) {
            InformePersonasDesactualizadasDTO dto = new InformePersonasDesactualizadasDTO();
            dto.idDatosPersonal = ((Number) row.get("id_datos_personal")).longValue();
            dto.documento = (String) row.get("documento");
            dto.nombreCompleto = (String) row.get("nombre_completo");
            dto.fechaActualizacion = row.get("fecha_actualizacion") == null
                    ? null : row.get("fecha_actualizacion").toString();
            dto.saldoAportes = ((Number) row.get("saldo_aportes")).doubleValue();
            dto.fechaAperturaCuenta = row.get("fecha_apertura_cuenta") == null
                    ? null : row.get("fecha_apertura_cuenta").toString();

            // La vista contiene solo la última actualización conocida.
            // Una actualización posterior al corte no permite reconstruir el pasado.
            if (dto.fechaActualizacion != null
                    && LocalDate.parse(dto.fechaActualizacion).isAfter(fechaCorte)) {
                dto.diasDesactualizado = null;
                dto.estado = "SIN_HISTORIAL";
            } else if (dto.fechaActualizacion == null) {
                dto.diasDesactualizado = null;
                dto.estado = "SIN_FECHA";
            } else {
                dto.diasDesactualizado = (int) ChronoUnit.DAYS.between(
                        LocalDate.parse(dto.fechaActualizacion), fechaCorte);
                dto.estado = dto.diasDesactualizado > 365
                        ? "DESACTUALIZADO" : "ACTUALIZADO";
            }

            dto.telefono = (String) row.get("telefono");
            dto.celularUno = (String) row.get("celular_uno");
            dto.celularDos = (String) row.get("celular_dos");
            dto.correoPersonal = (String) row.get("correo_personal");
            dto.nombreZona = (String) row.get("nombre_zona");
            dto.nombreSubZona = (String) row.get("nombre_sub_zona");
            dto.recibeLlamadas = (Boolean) row.get("recibe_llamadas");
            dto.recibeMsm = (Boolean) row.get("recibe_msm");
            dto.recibeEmails = (Boolean) row.get("recibe_emails");
            dto.recibeCartas = (Boolean) row.get("recibe_cartas");
            dto.recibeRedesSociales = (Boolean) row.get("recibe_redes_sociales");
            resultado.add(dto);
        }
        return resultado;
    }
}
