package co.assip.erp.cartera.gestion_cobro.abogados;

import co.assip.erp.cartera.gestion_cobro.abogados.dto.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Repository
@RequiredArgsConstructor
public class AbogadosRepository {
    private final JdbcTemplate jdbc;
    private static final String BASE = """
        SELECT a.*, p.documento,
               concat_ws(' ', p.nombres, p.primer_apellido, p.segundo_apellido) nombre
        FROM cartera.abogados a
        JOIN hoja_vida.datos_personales p USING (id_datos_personal)
        """;

    private final org.springframework.jdbc.core.RowMapper<AbogadoResponseDTO> mapper = (r, n) ->
        new AbogadoResponseDTO(r.getInt("id_abogado"), r.getInt("id_datos_personal"),
            r.getString("documento"), r.getString("nombre"), r.getString("tarjeta_profesional"),
            r.getString("firma"), r.getString("observaciones"), r.getBoolean("activo"));

    public List<AbogadoResponseDTO> listar() {
        return jdbc.query(BASE + " ORDER BY nombre", mapper);
    }

    public AbogadoResponseDTO obtener(int id) {
        return jdbc.query(BASE + " WHERE a.id_abogado = ?", mapper, id).stream()
            .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Abogado no encontrado"));
    }

    public List<AbogadoPersonaDTO> personas(String texto) {
        return jdbc.query("""
            SELECT p.id_datos_personal, p.documento,
                   concat_ws(' ', p.nombres, p.primer_apellido, p.segundo_apellido) nombre
            FROM hoja_vida.datos_personales p
            WHERE NOT EXISTS (SELECT 1 FROM cartera.abogados a WHERE a.id_datos_personal=p.id_datos_personal)
              AND (p.documento ILIKE ? OR concat_ws(' ', p.nombres, p.primer_apellido, p.segundo_apellido) ILIKE ?)
            ORDER BY nombre LIMIT 30
            """, (r,n) -> new AbogadoPersonaDTO(r.getInt(1), r.getString(2), r.getString(3)),
            "%" + texto + "%", "%" + texto + "%");
    }

    public int crear(AbogadoRequestDTO d, int usuario) {
        return jdbc.queryForObject("""
            INSERT INTO cartera.abogados (id_datos_personal, tarjeta_profesional, observaciones,
                activo, fk_seguridad_creacion, fk_seguridad_edicion)
            VALUES (?, ?, ?, ?, ?, ?) RETURNING id_abogado
            """, Integer.class, d.idDatosPersonal(), d.tarjetaProfesional(), d.observaciones(),
            d.activo(), usuario, usuario);
    }

    public void editar(int id, AbogadoRequestDTO d, int usuario) {
        jdbc.update("""
            UPDATE cartera.abogados SET tarjeta_profesional=?, observaciones=?, activo=?,
                fk_seguridad_edicion=?, fecha_edicion=CURRENT_TIMESTAMP WHERE id_abogado=?
            """, d.tarjetaProfesional(), d.observaciones(), d.activo(), usuario, id);
    }

    public void firma(int id, String nombre, int usuario) {
        jdbc.update("""
            UPDATE cartera.abogados SET firma=?, fk_seguridad_edicion=?,
                fecha_edicion=CURRENT_TIMESTAMP WHERE id_abogado=?
            """, nombre, usuario, id);
    }
}
