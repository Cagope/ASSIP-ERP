package co.assip.erp.consultas.composicion_saldos;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class ComposicionSaldosRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> perfiles(List<Long> personas) {
        if (personas.isEmpty()) {
            return List.of();
        }
        return jdbc.queryForList("""
            SELECT DISTINCT ON (id_datos_personal)
                id_datos_personal, documento, nombres, primer_apellido,
                segundo_apellido, nombre_genero, estrato_social,
                nombre_escolaridad, nombre_estado_civil, fecha_nacimiento,
                nombre_ocupacion, nombre_sector_economico, ciudad_residencia,
                nombre_zona, nombre_sub_zona, nombre_tipo_vivienda,
                cabeza_familia, numero_hijos, valor_salario, otros_ingresos,
                total_activos, total_pasivos, fecha_actualizacion,
                direccion_residencia, barrio, telefono, celular_uno,
                celular_dos, correo_personal
            FROM reporting.vw_hoja_vida_general_total_reciente
            WHERE id_datos_personal IN (:personas)
            ORDER BY id_datos_personal, fecha_actualizacion DESC NULLS LAST
            """, Map.of("personas", personas));
    }
}
