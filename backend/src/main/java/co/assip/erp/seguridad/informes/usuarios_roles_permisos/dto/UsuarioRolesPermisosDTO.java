
package co.assip.erp.seguridad.informes.usuarios_roles_permisos.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Información de consulta del informe Usuarios, Roles y Permisos.
 * No expone contraseñas, tokens ni información sensible de autenticación.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioRolesPermisosDTO {

    private Integer idUsuario;
    private String username;
    private String nombreCompleto;
    private String documento;
    private String nombres;
    private String primerApellido;
    private String segundoApellido;
    private String email;
    private Boolean usuarioActivo;
    private Boolean usuarioBloqueado;
    private LocalDateTime fechaInicioVigencia;
    private LocalDateTime fechaFinVigencia;
    private Boolean accesoUsuarioVigente;

    @Builder.Default
    private List<RolAsignadoDTO> roles = new ArrayList<>();

    /** Permisos efectivos sin duplicados, aunque provengan de varios roles. */
    @Builder.Default
    private List<PermisoDTO> permisosEfectivos = new ArrayList<>();

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RolAsignadoDTO {

        private Long idUsuarioRol;
        private Integer idRol;
        private String nombreRol;
        private String descripcionRol;
        private Boolean rolActivo;
        private Boolean asignacionActiva;
        private LocalDateTime fechaDesde;
        private LocalDateTime fechaHasta;
        private Boolean asignacionVigente;
        private Boolean accesoEfectivo;

        @Builder.Default
        private List<PermisoDTO> permisos = new ArrayList<>();
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PermisoDTO {

        private Integer idPermiso;
        private String codigo;
        private String descripcion;
        private Boolean activo;
        private Boolean efectivo;
    }
}
