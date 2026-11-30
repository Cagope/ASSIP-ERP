
package co.assip.erp.seguridad.informes.usuarios_roles_permisos;

import co.assip.erp.seguridad.informes.usuarios_roles_permisos.dto.UsuarioRolesPermisosDTO;
import co.assip.erp.seguridad.permisos.Permiso;
import co.assip.erp.seguridad.roles.Rol;
import co.assip.erp.seguridad.rolespermisos.RolPermiso;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.usuariosroles.UsuarioRol;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Servicio de consulta del informe Usuarios, Roles y Permisos.
 *
 * Conserva las asignaciones históricas y diferencia los
 * permisos configurados de los permisos efectivos.
 *
 * No modifica información de Seguridad.
 */
@Service
@RequiredArgsConstructor
public class UsuarioRolesPermisosService {

    private final UsuarioRolesPermisosRepository repository;

    /**
     * Genera el informe completo.
     *
     * Incluye usuarios sin roles y asignaciones históricas.
     */
    @Transactional(readOnly = true)
    public List<UsuarioRolesPermisosDTO> consultarInforme() {

        LocalDateTime fechaConsulta = LocalDateTime.now();

        List<Usuario> usuarios = repository.findAll();
        Map<Integer, UsuarioRolesPermisosRepository.IdentificacionUsuario> identificaciones =
                new HashMap<>();
        for (UsuarioRolesPermisosRepository.IdentificacionUsuario dato :
                repository.listarIdentificaciones()) {
            identificaciones.put(dato.getIdUsuario(), dato);
        }

        List<UsuarioRol> asignaciones =
                repository.consultarAsignacionesRoles();

        List<RolPermiso> relacionesPermisos =
                repository.consultarPermisosPorRol();

        Map<Integer, List<UsuarioRol>> rolesPorUsuario =
                new HashMap<>();

        for (UsuarioRol asignacion : asignaciones) {

            Integer idUsuario =
                    asignacion.getUsuario().getIdUsuario();

            rolesPorUsuario
                    .computeIfAbsent(
                            idUsuario,
                            id -> new ArrayList<>()
                    )
                    .add(asignacion);
        }

        Map<Integer, List<Permiso>> permisosPorRol =
                new HashMap<>();

        for (RolPermiso relacion : relacionesPermisos) {

            Integer idRol = relacion.getRol().getIdRol();

            permisosPorRol
                    .computeIfAbsent(
                            idRol,
                            id -> new ArrayList<>()
                    )
                    .add(relacion.getPermiso());
        }

        List<UsuarioRolesPermisosDTO> resultado =
                new ArrayList<>();

        usuarios.sort(
                Comparator.comparing(
                        Usuario::getUsername,
                        Comparator.nullsLast(
                                String.CASE_INSENSITIVE_ORDER
                        )
                )
        );

        for (Usuario usuario : usuarios) {

            UsuarioRolesPermisosRepository.IdentificacionUsuario identificacion =
                    identificaciones.get(usuario.getIdUsuario());

            boolean usuarioVigente =
                    esUsuarioVigente(usuario, fechaConsulta);

            UsuarioRolesPermisosDTO usuarioDTO =
                    UsuarioRolesPermisosDTO.builder()
                            .idUsuario(usuario.getIdUsuario())
                            .username(usuario.getUsername())
                            .nombreCompleto(
                                    usuario.getNombreCompleto()
                            )
                            .documento(identificacion == null ? null : identificacion.getDocumento())
                            .nombres(identificacion == null ? null : identificacion.getNombres())
                            .primerApellido(identificacion == null ? null : identificacion.getPrimerApellido())
                            .segundoApellido(identificacion == null ? null : identificacion.getSegundoApellido())
                            .email(usuario.getEmail())
                            .usuarioActivo(usuario.getActivo())
                            .usuarioBloqueado(
                                    usuario.getBloqueado()
                            )
                            .fechaInicioVigencia(
                                    usuario.getFechaInicioVigencia()
                            )
                            .fechaFinVigencia(
                                    usuario.getFechaFinVigencia()
                            )
                            .accesoUsuarioVigente(usuarioVigente)
                            .build();

            List<UsuarioRol> rolesAsignados =
                    rolesPorUsuario.getOrDefault(
                            usuario.getIdUsuario(),
                            List.of()
                    );

            Map<Integer, UsuarioRolesPermisosDTO.PermisoDTO>
                    permisosEfectivos = new LinkedHashMap<>();

            for (UsuarioRol asignacion : rolesAsignados) {

                Rol rol = asignacion.getRol();

                boolean asignacionVigente =
                        esAsignacionVigente(
                                asignacion,
                                fechaConsulta
                        );

                boolean accesoRolEfectivo =
                        usuarioVigente
                                && asignacionVigente
                                && Boolean.TRUE.equals(rol.getActivo());

                UsuarioRolesPermisosDTO.RolAsignadoDTO rolDTO =
                        UsuarioRolesPermisosDTO.RolAsignadoDTO
                                .builder()
                                .idUsuarioRol(
                                        asignacion.getIdUsuarioRol()
                                )
                                .idRol(rol.getIdRol())
                                .nombreRol(rol.getNombreRol())
                                .descripcionRol(
                                        rol.getDescripcion()
                                )
                                .rolActivo(rol.getActivo())
                                .asignacionActiva(
                                        asignacion.getActivo()
                                )
                                .fechaDesde(
                                        asignacion.getFechaDesde()
                                )
                                .fechaHasta(
                                        asignacion.getFechaHasta()
                                )
                                .asignacionVigente(
                                        asignacionVigente
                                )
                                .accesoEfectivo(
                                        accesoRolEfectivo
                                )
                                .build();

                List<Permiso> permisos =
                        permisosPorRol.getOrDefault(
                                rol.getIdRol(),
                                List.of()
                        );

                for (Permiso permiso : permisos) {

                    boolean permisoEfectivo =
                            accesoRolEfectivo
                                    && Boolean.TRUE.equals(
                                    permiso.getActivo()
                            );

                    UsuarioRolesPermisosDTO.PermisoDTO permisoDTO =
                            construirPermisoDTO(
                                    permiso,
                                    permisoEfectivo
                            );

                    rolDTO.getPermisos().add(permisoDTO);

                    if (permisoEfectivo) {

                        permisosEfectivos.putIfAbsent(
                                permiso.getIdPermiso(),
                                permisoDTO
                        );
                    }
                }

                ordenarPermisos(rolDTO.getPermisos());

                usuarioDTO.getRoles().add(rolDTO);
            }

            usuarioDTO.getRoles().sort(
                    Comparator.comparing(
                            UsuarioRolesPermisosDTO.RolAsignadoDTO
                                    ::getNombreRol,
                            Comparator.nullsLast(
                                    String.CASE_INSENSITIVE_ORDER
                            )
                    ).thenComparing(
                            UsuarioRolesPermisosDTO.RolAsignadoDTO
                                    ::getFechaDesde,
                            Comparator.nullsLast(
                                    Comparator.naturalOrder()
                            )
                    )
            );

            usuarioDTO.setPermisosEfectivos(
                    new ArrayList<>(permisosEfectivos.values())
            );

            ordenarPermisos(
                    usuarioDTO.getPermisosEfectivos()
            );

            resultado.add(usuarioDTO);
        }

        return resultado;
    }

    /**
     * Consulta el informe de un usuario específico.
     */
    @Transactional(readOnly = true)
    public UsuarioRolesPermisosDTO consultarPorUsuario(
            Integer idUsuario
    ) {

        return consultarInforme()
                .stream()
                .filter(usuario ->
                        usuario.getIdUsuario().equals(idUsuario)
                )
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No existe el usuario solicitado."
                        )
                );
    }

    /**
     * Determina si la cuenta está habilitada en la fecha
     * de consulta.
     */
    private boolean esUsuarioVigente(
            Usuario usuario,
            LocalDateTime fechaConsulta
    ) {

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            return false;
        }

        if (Boolean.TRUE.equals(usuario.getBloqueado())) {
            return false;
        }

        if (usuario.getFechaInicioVigencia() != null
                && usuario.getFechaInicioVigencia()
                .isAfter(fechaConsulta)) {
            return false;
        }

        if (usuario.getFechaFinVigencia() != null
                && usuario.getFechaFinVigencia()
                .isBefore(fechaConsulta)) {
            return false;
        }

        return true;
    }

    /**
     * Determina si la asignación del rol está vigente.
     */
    private boolean esAsignacionVigente(
            UsuarioRol asignacion,
            LocalDateTime fechaConsulta
    ) {

        if (!Boolean.TRUE.equals(asignacion.getActivo())) {
            return false;
        }

        if (asignacion.getFechaDesde() == null
                || asignacion.getFechaDesde()
                .isAfter(fechaConsulta)) {
            return false;
        }

        return asignacion.getFechaHasta() == null
                || !asignacion.getFechaHasta()
                .isBefore(fechaConsulta);
    }

    /**
     * Construye la representación de un permiso.
     */
    private UsuarioRolesPermisosDTO.PermisoDTO construirPermisoDTO(
            Permiso permiso,
            boolean efectivo
    ) {

        return UsuarioRolesPermisosDTO.PermisoDTO.builder()
                .idPermiso(permiso.getIdPermiso())
                .codigo(permiso.getCodigo())
                .descripcion(permiso.getDescripcion())
                .activo(permiso.getActivo())
                .efectivo(efectivo)
                .build();
    }

    /**
     * Ordena los permisos por código.
     */
    private void ordenarPermisos(
            List<UsuarioRolesPermisosDTO.PermisoDTO> permisos
    ) {

        permisos.sort(
                Comparator.comparing(
                        UsuarioRolesPermisosDTO.PermisoDTO::getCodigo,
                        Comparator.nullsLast(
                                String.CASE_INSENSITIVE_ORDER
                        )
                )
        );
    }
}
