package co.assip.erp.sarlaft.informes.regla002;

import co.assip.erp.sarlaft.informes.regla002.dto.InformeRegla002DTO;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class Regla002Repository {
    private final NamedParameterJdbcTemplate jdbc;

    public Regla002Repository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<InformeRegla002DTO> informeRegla002(Map<String, Object> filtros) {

        String sql = """
        SELECT
            d.id_datos_personal,
            hv.documento,
            hv.tipo_documento,
            hv.nombre_tipo_documento,

            -- Construir nombre completo desde HV
            TRIM(CONCAT(hv.nombres, ' ', hv.primer_apellido, ' ', COALESCE(hv.segundo_apellido, '')))
                AS nombre_completo,

            -- Zona / Subzona
            hv.nombre_zona,
            hv.nombre_sub_zona,

            -- Contacto
            hv.telefono,
            hv.celular_uno,
            hv.celular_dos,
            hv.correo_personal,

            -- Permisos especiales
            hv.recibe_llamadas,
            hv.recibe_msm,
            hv.recibe_emails,
            hv.recibe_cartas,
            hv.recibe_redes_sociales,

            -- Cuenta aportes
            d.saldo_actual_cuenta AS saldo_aportes,
            d.fecha_apertura_cuenta,

            hv.fecha_nacimiento,
            EXTRACT(YEAR FROM age(CURRENT_DATE, hv.fecha_nacimiento))::int AS edad

        FROM depositos.vw_depositos_cuentas_ahorro_total d

        INNER JOIN depositos.formas_ahorro fa
            ON fa.id_forma_ahorro = d.id_forma_ahorro

        LEFT JOIN reporting.vw_hoja_vida_general_total_reciente hv
            ON hv.id_datos_personal = d.id_datos_personal

        WHERE 1 = 1
          AND CAST(hv.tipo_persona AS TEXT) = '1'
          AND fa.codigo_forma = '01'
          AND d.saldo_actual_cuenta > 0
          AND (
                (EXTRACT(YEAR FROM age(CURRENT_DATE, hv.fecha_nacimiento)) >= 7
                 AND CAST(hv.tipo_documento AS TEXT) = 'R')
               OR
                (EXTRACT(YEAR FROM age(CURRENT_DATE, hv.fecha_nacimiento)) >= 18
                 AND CAST(hv.tipo_documento AS TEXT) <> 'C')
              )

        ORDER BY hv.nombre_zona, hv.nombre_sub_zona, nombre_completo
        """;

        List<Map<String, Object>> rows = jdbc.queryForList(sql, Map.of());

        List<InformeRegla002DTO> lista = new ArrayList<>();

        for (Map<String, Object> row : rows) {

            InformeRegla002DTO dto = new InformeRegla002DTO();

            dto.idDatosPersonal    = row.get("id_datos_personal") != null
                    ? ((Number) row.get("id_datos_personal")).longValue() : null;

            dto.documento          = (String) row.get("documento");
            dto.tipoDocumento      = (String) row.get("tipo_documento");
            dto.nombreTipoDocumento = (String) row.get("nombre_tipo_documento");
            dto.nombreCompleto     = (String) row.get("nombre_completo");

            // Zona
            dto.nombreZona         = (String) row.get("nombre_zona");
            dto.nombreSubZona      = (String) row.get("nombre_sub_zona");

            // Contacto
            dto.telefono        = (String) row.get("telefono");
            dto.celularUno      = (String) row.get("celular_uno");
            dto.celularDos      = (String) row.get("celular_dos");
            dto.correoPersonal  = (String) row.get("correo_personal");

            // Permisos
            dto.recibeLlamadas       = (Boolean) row.get("recibe_llamadas");
            dto.recibeMsm            = (Boolean) row.get("recibe_msm");
            dto.recibeEmails         = (Boolean) row.get("recibe_emails");
            dto.recibeCartas         = (Boolean) row.get("recibe_cartas");
            dto.recibeRedesSociales  = (Boolean) row.get("recibe_redes_sociales");

            // Cuenta
            dto.saldoAportes = row.get("saldo_aportes") != null
                    ? ((Number) row.get("saldo_aportes")).doubleValue() : 0;

            dto.fechaAperturaCuenta = row.get("fecha_apertura_cuenta") != null
                    ? row.get("fecha_apertura_cuenta").toString() : null;

            // Edad
            dto.edad = row.get("edad") != null ? ((Number) row.get("edad")).intValue() : null;

            // Motivo
            String tipoDoc = dto.tipoDocumento;
            if (dto.edad != null && dto.edad >= 7 && "R".equals(tipoDoc)) {
                dto.motivo = ">= 7 años con Registro Civil (debería tener Tarjeta de Identidad)";
            }
            else if (dto.edad != null && dto.edad >= 18 && !"C".equals(tipoDoc)) {
                dto.motivo = ">= 18 años sin Cédula de Ciudadanía";
            } else {
                dto.motivo = "Documento no corresponde a la edad";
            }

            lista.add(dto);
        }

        return lista;
    }
}
