package co.assip.erp.seguridad.permisos;

import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;

import java.util.List;
import co.assip.erp.seguridad.auditoria.LogEventoService;

/**
 * API REST para la administración del catálogo de permisos del ERP.
 *
 * Un permiso representa una capacidad funcional del sistema.
 * La asignación de permisos a roles se administra mediante
 * el proceso Roles-Permisos.
 */
@RestController
@RequestMapping("/seguridad/permisos")
@RequiredArgsConstructor
public class PermisoController {

    private final PermisoService permisoService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    /**
     * Consulta todos los permisos registrados.
     *
     * Requiere el permiso PERMISOS_VIEW.
     */
    @GetMapping
    public ResponseEntity<List<Permiso>> listar(
            @RequestParam(value = "auditar", defaultValue = "false") boolean auditar,
            HttpServletRequest request
    ) {

        validarAcceso(request, "PERMISOS_VIEW");

        List<Permiso> permisos = permisoService.listar();
        if (auditar) {
            long activos = permisos.stream().filter(p -> Boolean.TRUE.equals(p.getActivo())).count();
            registrar("CONSULTAR PERMISOS", "Permisos=" + permisos.size()
                    + " | Activos=" + activos + " | Inactivos=" + (permisos.size() - activos), request);
        }
        return ResponseEntity.ok(permisos);
    }

    /**
     * Consulta un permiso por su identificador.
     *
     * Requiere el permiso PERMISOS_VIEW.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Permiso> buscar(
            @PathVariable Integer id,
            HttpServletRequest request
    ) {

        validarAcceso(request, "PERMISOS_VIEW");

        return ResponseEntity.ok(
                permisoService.buscarPorId(id)
        );
    }

    /**
     * Crea un nuevo permiso en el catálogo.
     *
     * La creación del permiso no lo asigna automáticamente
     * a ningún rol.
     *
     * Requiere el permiso PERMISOS_EDIT.
     */
    @PostMapping
    public ResponseEntity<Permiso> crear(
            @RequestBody Permiso permiso,
            HttpServletRequest request
    ) {

        validarAcceso(request, "PERMISOS_EDIT");

        Permiso creado = permisoService.crear(permiso);
        registrar("CREAR PERMISO", detalle(creado), request);
        return ResponseEntity.ok(creado);
    }

    /**
     * Actualiza los datos de un permiso existente.
     *
     * No modifica los roles que tienen asignado el permiso.
     *
     * Requiere el permiso PERMISOS_EDIT.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Permiso> actualizar(
            @PathVariable Integer id,
            @RequestBody Permiso permiso,
            HttpServletRequest request
    ) {

        validarAcceso(request, "PERMISOS_EDIT");

        String anterior = detalle(permisoService.buscarPorId(id));
        Permiso actualizado = permisoService.actualizar(id, permiso);
        registrar("MODIFICAR PERMISO", "Anterior: " + anterior + " | Nuevo: " + detalle(actualizado), request);
        return ResponseEntity.ok(actualizado);
    }

    /**
     * Activa o desactiva un permiso sin eliminarlo físicamente.
     *
     * Las relaciones existentes con roles se conservan.
     *
     * Requiere el permiso PERMISOS_EDIT.
     */
    @PatchMapping("/{id}/estado")
    public ResponseEntity<Permiso> cambiarEstado(
            @PathVariable Integer id,
            @RequestParam boolean activo,
            HttpServletRequest request
    ) {

        validarAcceso(request, "PERMISOS_EDIT");

        String anterior = estado(permisoService.buscarPorId(id));
        Permiso actualizado = permisoService.cambiarEstado(id, activo);
        registrar(Boolean.TRUE.equals(actualizado.getActivo()) ? "ACTIVAR PERMISO" : "DESACTIVAR PERMISO",
                "Permiso=" + actualizado.getCodigo() + " | Estado anterior=" + anterior
                        + " | Estado nuevo=" + estado(actualizado), request);
        return ResponseEntity.ok(actualizado);
    }

    private String estado(Permiso permiso) {
        return Boolean.TRUE.equals(permiso.getActivo()) ? "ACTIVO" : "INACTIVO";
    }

    private String detalle(Permiso permiso) {
        return "Permiso=" + permiso.getCodigo() + " | Descripcion="
                + (permiso.getDescripcion() == null ? "" : permiso.getDescripcion())
                + " | Estado=" + estado(permiso);
    }

    private void registrar(String accion, String descripcion, HttpServletRequest request) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "SEGURIDAD", accion, descripcion, request);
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