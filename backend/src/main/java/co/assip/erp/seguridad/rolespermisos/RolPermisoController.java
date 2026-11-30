package co.assip.erp.seguridad.rolespermisos;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.roles.RolRepository;
import co.assip.erp.seguridad.rolespermisos.dto.RolPermisoDTO;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * API REST para administrar la asignación de permisos a roles.
 *
 * Este proceso modifica exclusivamente las relaciones almacenadas
 * en seguridad.rol_permisos y nunca elimina permisos del catálogo.
 */
@RestController
@RequestMapping("/seguridad/rol-permisos")
@RequiredArgsConstructor
public class RolPermisoController {

    private final RolPermisoService rolPermisoService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final RolRepository rolRepository;

    /**
     * Consulta los permisos asignados a un rol.
     *
     * Requiere el permiso ROLES_VIEW.
     */
    @GetMapping("/{idRol}")
    public ResponseEntity<List<RolPermisoDTO>> listar(
            @PathVariable Integer idRol,
            HttpServletRequest request
    ) {

        validarAcceso(request, "ROLES_VIEW");

        List<RolPermisoDTO> permisos = rolPermisoService.listarPermisos(idRol);
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "SEGURIDAD",
                "CONSULTAR PERMISOS DEL ROL",
                "Rol=" + nombreRol(idRol) + " | Permisos asignados=" + permisos.size(),
                request
        );
        return ResponseEntity.ok(permisos);
    }

    /**
     * Reemplaza la configuración completa de permisos de un rol.
     *
     * El cuerpo contiene los identificadores de los permisos
     * que deben quedar asignados al rol.
     *
     * Requiere el permiso ROLES_EDIT.
     */
    @PutMapping("/{idRol}")
    public ResponseEntity<List<RolPermisoDTO>> asignar(
            @PathVariable Integer idRol,
            @RequestBody List<Integer> idPermisos,
            HttpServletRequest request
    ) {

        validarAcceso(request, "ROLES_EDIT");

        String rol = nombreRol(idRol);
        Set<String> anteriores = codigos(rolPermisoService.listarPermisos(idRol));
        List<RolPermisoDTO> resultado = rolPermisoService.asignarPermisos(idRol, idPermisos);
        Set<String> actuales = codigos(resultado);

        Set<String> agregados = new TreeSet<>(actuales);
        agregados.removeAll(anteriores);
        Set<String> retirados = new TreeSet<>(anteriores);
        retirados.removeAll(actuales);

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "SEGURIDAD",
                "MODIFICAR PERMISOS DEL ROL",
                "Rol=" + rol
                        + " | Permisos anteriores=" + anteriores.size()
                        + " | Permisos nuevos=" + actuales.size()
                        + " | Agregados (" + agregados.size() + ")=" + detalle(agregados)
                        + " | Retirados (" + retirados.size() + ")=" + detalle(retirados),
                request
        );
        return ResponseEntity.ok(resultado);
    }

    // Identificadores funcionales para la auditoría.
    private String nombreRol(Integer idRol) {
        return rolRepository.findById(idRol)
                .orElseThrow(() -> new IllegalArgumentException("No existe el rol indicado."))
                .getNombreRol();
    }

    private Set<String> codigos(List<RolPermisoDTO> permisos) {
        return permisos.stream()
                .map(RolPermisoDTO::codigo)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private String detalle(Set<String> codigos) {
        return codigos.isEmpty() ? "NINGUNO" : String.join(", ", codigos);
    }

    /**
     * Obtiene el usuario autenticado y valida el permiso requerido
     * para ejecutar la operación.
     */
    private void validarAcceso(
            HttpServletRequest request,
            String permiso
    ) {

        Integer idUsuario = usuarioSesionService.idUsuario();

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(idUsuario);

        accessValidator.validarAcceso(
                usuarioActual,
                permiso
        );
    }
}