package co.assip.erp.sarlaft.informes.asociados_desactualizados_cartera;

import co.assip.erp.sarlaft.informes.asociados_desactualizados_cartera.dto.InformeAsociadosDesactualizadosCarteraDTO;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class AsociadosDesactualizadosCarteraRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public AsociadosDesactualizadosCarteraRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<InformeAsociadosDesactualizadosCarteraDTO> consultar(LocalDate fechaCorte, List<Integer> agencias) {
        if (agencias.isEmpty()) return List.of();
        String sql = """
            WITH cartera_vigente AS MATERIALIZED (
                SELECT id_datos_personal, COUNT(*) AS cantidad_creditos,
                       SUM(saldo_actual) AS saldo_cartera
                FROM cartera.vw_cartera_creditos_total
                WHERE saldo_actual > 0 AND id_agencia IN (:agencias)
                GROUP BY id_datos_personal
            ),
            hv_unica AS (
                SELECT DISTINCT ON (h.id_datos_personal)
                    h.id_datos_personal,
                    h.documento,
                    h.primer_apellido,
                    h.segundo_apellido,
                    h.nombres,
                    h.fecha_actualizacion,
                    h.telefono,
                    h.celular_uno,
                    h.celular_dos,
                    h.correo_personal,
                    h.nombre_zona,
                    h.nombre_sub_zona,
                    h.recibe_llamadas,
                    h.recibe_msm,
                    h.recibe_emails,
                    h.recibe_cartas,
                    h.recibe_redes_sociales
                FROM reporting.vw_hoja_vida_general_total_reciente h
                INNER JOIN cartera_vigente c
                    ON c.id_datos_personal = h.id_datos_personal
                ORDER BY h.id_datos_personal, h.fecha_actualizacion DESC NULLS LAST
            )
            SELECT
                a.id_datos_personal,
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
                a.saldo_cartera,
                a.cantidad_creditos
            FROM cartera_vigente a
            LEFT JOIN hv_unica hv ON hv.id_datos_personal = a.id_datos_personal
            ORDER BY nombre_completo, hv.documento
            """;

        Map<String, Object> params = new HashMap<>();
        params.put("agencias", agencias);
        List<Map<String, Object>> rows = jdbc.queryForList(sql, params);
        List<InformeAsociadosDesactualizadosCarteraDTO> resultado = new ArrayList<>();

        for (Map<String, Object> row : rows) {
            InformeAsociadosDesactualizadosCarteraDTO dto = new InformeAsociadosDesactualizadosCarteraDTO();
            dto.idDatosPersonal = ((Number) row.get("id_datos_personal")).longValue();
            dto.documento = (String) row.get("documento");
            dto.nombreCompleto = (String) row.get("nombre_completo");
            dto.fechaActualizacion = row.get("fecha_actualizacion") == null
                    ? null : row.get("fecha_actualizacion").toString();
            dto.saldoCartera = new java.math.BigDecimal(row.get("saldo_cartera").toString());
            dto.cantidadCreditos = ((Number) row.get("cantidad_creditos")).longValue();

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
