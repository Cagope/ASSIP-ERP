
package co.assip.erp.seguridad.informes.usuarios_roles_permisos;

import co.assip.erp.seguridad.rolespermisos.RolPermiso;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.usuariosroles.UsuarioRol;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Consultas para el informe de Usuarios, Roles y Permisos.
 *
 * Utiliza las entidades existentes de Seguridad.
 * Incluye asignaciones históricas para fines de auditoría.
 */
@Repository
public interface UsuarioRolesPermisosRepository
        extends JpaRepository<Usuario, Integer> {

    /**
     * Consulta todas las asignaciones de roles de los usuarios.
     *
     * No filtra por estado ni vigencia porque el informe
     * debe permitir distinguir asignaciones históricas
     * de accesos efectivos.
     */
    @Query("""
            SELECT ur
            FROM UsuarioRol ur
            JOIN FETCH ur.usuario u
            JOIN FETCH ur.rol r
            ORDER BY u.username, r.nombreRol, ur.fechaDesde
            """)
    List<UsuarioRol> consultarAsignacionesRoles();

    /**
     * Consulta las asignaciones de roles de un usuario.
     */
    @Query("""
            SELECT ur
            FROM UsuarioRol ur
            JOIN FETCH ur.usuario u
            JOIN FETCH ur.rol r
            WHERE u.idUsuario = :idUsuario
            ORDER BY r.nombreRol, ur.fechaDesde
            """)
    List<UsuarioRol> consultarRolesPorUsuario(
            @Param("idUsuario") Integer idUsuario
    );

    /**
     * Consulta todos los permisos asignados a roles.
     *
     * Incluye roles y permisos inactivos para conservar
     * la información histórica de configuración.
     */
    @Query("""
            SELECT rp
            FROM RolPermiso rp
            JOIN FETCH rp.rol r
            JOIN FETCH rp.permiso p
            ORDER BY r.nombreRol, p.codigo
            """)
    List<RolPermiso> consultarPermisosPorRol();

    /**
     * Consulta los permisos configurados para un rol.
     */
    @Query("""
            SELECT rp
            FROM RolPermiso rp
            JOIN FETCH rp.rol r
            JOIN FETCH rp.permiso p
            WHERE r.idRol = :idRol
            ORDER BY p.codigo
            """)
    List<RolPermiso> consultarPermisosDeRol(
            @Param("idRol") Integer idRol
    );
    /** Identificación de la persona vinculada, sin alterar las cuentas técnicas. */
    interface IdentificacionUsuario {
        Integer getIdUsuario();
        String getDocumento();
        String getNombres();
        String getPrimerApellido();
        String getSegundoApellido();
    }

    @Query(value = """
            SELECT u.id_usuario AS "idUsuario",
                   dp.documento AS "documento",
                   dp.nombres AS "nombres",
                   dp.primer_apellido AS "primerApellido",
                   dp.segundo_apellido AS "segundoApellido"
            FROM seguridad.usuarios u
            LEFT JOIN hoja_vida.datos_personales dp
              ON dp.id_datos_personal = u.id_datos_personal
            """, nativeQuery = true)
    List<IdentificacionUsuario> listarIdentificaciones();

}
