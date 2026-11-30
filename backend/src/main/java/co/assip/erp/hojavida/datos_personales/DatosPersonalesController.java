package co.assip.erp.hojavida.datos_personales;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

/**
 * Controlador REST para la gestión de Datos Personales.
 *
 * Endpoint base: /api/v1/hoja-vida/datos-personales
 *
 * Seguridad:
 * - Consulta: HOJAVIDA_PERSONA_VIEW
 * - Creación, actualización y eliminación: HOJAVIDA_PERSONA_EDIT
 */
@RestController
@RequestMapping("/hoja-vida/datos-personales")
public class DatosPersonalesController {

    private static final String PERMISO_VIEW =
            "HOJAVIDA_PERSONA_VIEW";

    private static final String PERMISO_EDIT =
            "HOJAVIDA_PERSONA_EDIT";

    private final DatosPersonalesService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public DatosPersonalesController(
            DatosPersonalesService service,
            UsuarioSesionService usuarioSesionService,
            AccessValidator accessValidator,
            LogEventoService logEventoService
    ) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
    }

    /**
     * Lista todos los registros de datos personales.
     */
    @GetMapping
    public List<DatosPersonales> listar() {

        validarAcceso(PERMISO_VIEW);

        return service.listar();
    }

    /**
     * Busca un registro de datos personales por su ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<DatosPersonales> buscarPorId(
            @PathVariable Integer id
    ) {

        validarAcceso(PERMISO_VIEW);

        Optional<DatosPersonales> dato =
                service.buscarPorId(id);

        return dato
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Crea un nuevo registro de datos personales.
     */
    @PostMapping
    public ResponseEntity<DatosPersonales> crear(
            @RequestBody DatosPersonales nuevo,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        DatosPersonales guardado =
                service.crear(nuevo);

        registrarAuditoria("CREAR PERSONA", guardado, request);
        return ResponseEntity.ok(guardado);
    }

    /**
     * Actualiza un registro existente por su ID.
     */
    @PutMapping("/{id}")
    public ResponseEntity<DatosPersonales> actualizar(
            @PathVariable Integer id,
            @RequestBody DatosPersonales actualizado,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<DatosPersonales> guardado = service.actualizar(id, actualizado);
        guardado.ifPresent(persona ->
                registrarAuditoria("MODIFICAR DATOS PERSONALES", persona, request)
        );
        return guardado.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Elimina un registro por su ID.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<DatosPersonales> anterior = service.buscarPorId(id);
        if (anterior.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (service.eliminar(id)) {
            registrarAuditoria("ELIMINAR PERSONA", anterior.get(), request);
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.notFound().build();
    }

    /** Registra una actuación funcional usando el usuario autenticado. */
    private void registrarAuditoria(
            String accion,
            DatosPersonales persona,
            HttpServletRequest request
    ) {
        String nombre = String.join(" ",
                valor(persona.getNombres()),
                valor(persona.getPrimerApellido()),
                valor(persona.getSegundoApellido())
        ).trim();
        String descripcion = accion + " de " + nombre
                + ", documento " + valor(persona.getDocumento()) + ".";
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "HOJA_VIDA",
                accion,
                descripcion,
                request
        );
    }

    private static String valor(String dato) {
        return dato == null ? "" : dato.trim();
    }

    /**
     * Obtiene el usuario autenticado y valida el permiso
     * requerido para ejecutar la operación.
     */
    private void validarAcceso(
            String permiso
    ) {

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        Usuario usuarioActual =
                new Usuario();

        usuarioActual.setIdUsuario(
                idUsuario
        );

        accessValidator.validarAcceso(
                usuarioActual,
                permiso
        );
    }
}