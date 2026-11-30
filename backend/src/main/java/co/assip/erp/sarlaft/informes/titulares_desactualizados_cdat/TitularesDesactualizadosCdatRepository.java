package co.assip.erp.sarlaft.informes.titulares_desactualizados_cdat;

import co.assip.erp.sarlaft.informes.titulares_desactualizados_cdat.dto.InformeTitularesDesactualizadosCdatDTO;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class TitularesDesactualizadosCdatRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public TitularesDesactualizadosCdatRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<InformeTitularesDesactualizadosCdatDTO.Agencia> agencias(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        return jdbc.query("""
            SELECT id_agencia, TRIM(codigo_agencia), nombre_agencia
            FROM general.datos_agencias
            WHERE id_agencia IN (:ids) AND TRIM(codigo_agencia) <> '00'
            ORDER BY codigo_agencia
            """, Map.of("ids", ids), (r, n) -> new InformeTitularesDesactualizadosCdatDTO.Agencia(r.getInt(1), r.getString(2), r.getString(3)));
    }

    public List<InformeTitularesDesactualizadosCdatDTO> consultar(LocalDate fechaCorte, List<Integer> agencias) {
        if (agencias.isEmpty()) return List.of();
        String sql = """
            WITH cdat_vigente AS MATERIALIZED (
                SELECT c.id_datos_personal, STRING_AGG(DISTINCT TRIM(g.codigo_agencia), ', ' ORDER BY TRIM(g.codigo_agencia)) AS agencia, COUNT(*) AS cantidad_cdats,
                       SUM(saldo_actual_cdat) AS saldo_cdat
                FROM cdat.cuentas_cdats c
                JOIN general.datos_agencias g ON g.id_agencia = c.id_agencia
                WHERE saldo_actual_cdat > 0 AND c.id_agencia IN (:agencias)
                GROUP BY c.id_datos_personal
            ),
            hv_unica AS (
                SELECT DISTINCT ON (h.id_datos_personal)
                    h.id_datos_personal,
                    h.documento,
                    h.tipo_persona,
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
                INNER JOIN cdat_vigente c
                    ON c.id_datos_personal = h.id_datos_personal
                ORDER BY h.id_datos_personal, h.fecha_actualizacion DESC NULLS LAST
            )
            SELECT
                a.id_datos_personal,
                a.agencia,
                hv.documento,
                CASE WHEN hv.tipo_persona = '2' THEN TRIM(hv.nombres)
                     ELSE TRIM(CONCAT_WS(' ', hv.primer_apellido, hv.segundo_apellido, hv.nombres)) END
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
                a.saldo_cdat,
                a.cantidad_cdats
            FROM cdat_vigente a
            LEFT JOIN hv_unica hv ON hv.id_datos_personal = a.id_datos_personal
            ORDER BY nombre_completo, hv.documento
            """;

        Map<String, Object> params = new HashMap<>();
        params.put("agencias", agencias);
        List<Map<String, Object>> rows = jdbc.queryForList(sql, params);
        List<InformeTitularesDesactualizadosCdatDTO> resultado = new ArrayList<>();

        for (Map<String, Object> row : rows) {
            InformeTitularesDesactualizadosCdatDTO dto = new InformeTitularesDesactualizadosCdatDTO();
            dto.idDatosPersonal = ((Number) row.get("id_datos_personal")).longValue();
            dto.agencia = (String) row.get("agencia");
            dto.documento = (String) row.get("documento");
            dto.nombreCompleto = (String) row.get("nombre_completo");
            dto.fechaActualizacion = row.get("fecha_actualizacion") == null
                    ? null : row.get("fecha_actualizacion").toString();
            dto.saldoCdat = new java.math.BigDecimal(row.get("saldo_cdat").toString());
            dto.cantidadCdats = ((Number) row.get("cantidad_cdats")).longValue();

            // La vista contiene solo la última actualización conocida.
            // Una actualización posterior al corte no permite reconstruir el pasado.
            if (dto.fechaActualizacion != null
                    && LocalDate.parse(dto.fechaActualizacion).isAfter(fechaCorte)) {
                dto.diasDesactualizado = null;
                dto.estado = "FECHA_FUTURA";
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
