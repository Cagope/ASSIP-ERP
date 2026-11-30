package co.assip.erp.hojavida.laboral;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.hojavida.datos_personales.DatosPersonales;
import co.assip.erp.hojavida.datos_personales.DatosPersonalesService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

/**
 * 🌐 Controlador REST — Laboral
 * Esquema: hoja_vida
 *
 * Seguridad:
 *  - GET                 → HOJAVIDA_PERSONA_VIEW
 *  - POST / PUT / DELETE → HOJAVIDA_PERSONA_EDIT
 */
@RestController
@RequestMapping("/hoja-vida/laborales")
public class LaboralController {

    private static final String PERMISO_VIEW =
            "HOJAVIDA_PERSONA_VIEW";

    private static final String PERMISO_EDIT =
            "HOJAVIDA_PERSONA_EDIT";

    private final LaboralService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final DatosPersonalesService datosPersonalesService;

    public LaboralController(
            LaboralService service,
            UsuarioSesionService usuarioSesionService,
            AccessValidator accessValidator,
            LogEventoService logEventoService,
            DatosPersonalesService datosPersonalesService
    ) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
        this.datosPersonalesService = datosPersonalesService;
    }

    // ==========================================================
    // 🔹 LISTAR TODOS
    // ==========================================================

    @GetMapping
    public ResponseEntity<List<Laboral>> listar() {

        validarAcceso(PERMISO_VIEW);

        List<Laboral> lista = service.listar();

        return ResponseEntity.ok(lista);
    }

    // ==========================================================
    // 🔹 OBTENER POR ID
    // ==========================================================

    @GetMapping("/{id}")
    public ResponseEntity<Laboral> obtener(
            @PathVariable Integer id
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ==========================================================
    // 🔹 OBTENER POR ID DE PERSONA
    // ==========================================================

    @GetMapping("/persona/{idDatosPersonal}")
    public ResponseEntity<Laboral> obtenerPorPersona(
            @PathVariable Integer idDatosPersonal
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.buscarPorPersona(idDatosPersonal)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ==========================================================
    // 🔹 CREAR NUEVO REGISTRO
    // ==========================================================

    @PostMapping
    public ResponseEntity<Laboral> crear(
            @RequestBody Laboral laboral,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        try {
            Laboral creado = service.crear(laboral);
            registrarAuditoria("CREAR DATOS LABORALES", creado, request);
            return ResponseEntity.ok(creado);

        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    // ==========================================================
    // 🔹 ACTUALIZAR REGISTRO EXISTENTE
    // ==========================================================

    @PutMapping("/{id}")
    public ResponseEntity<Laboral> actualizar(
            @PathVariable Integer id,
            @RequestBody Laboral laboral,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<Laboral> actualizado = service.actualizar(id, laboral);
        actualizado.ifPresent(registro ->
                registrarAuditoria("MODIFICAR DATOS LABORALES", registro, request)
        );
        return actualizado.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ==========================================================
    // 🔹 ELIMINAR REGISTRO
    // ==========================================================

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<Laboral> anterior = service.buscarPorId(id);
        if (anterior.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        if (service.eliminar(id)) {
            registrarAuditoria("ELIMINAR DATOS LABORALES", anterior.get(), request);
        }

        return ResponseEntity.noContent().build();
    }

    // ==========================================================
    // 🔐 SEGURIDAD
    // ==========================================================

    /** Registra la actuación con identificación del titular de la hoja de vida. */
    private void registrarAuditoria(
            String accion,
            Laboral registro,
            HttpServletRequest request
    ) {
        String titular = datosPersonalesService.buscarPorId(registro.getIdDatosPersonal())
                .map(this::descripcionPersona)
                .orElse("titular de hoja de vida no disponible");

        String descripcion = accion + " del " + titular
                + "; empresa " + valor(registro.getNombreEmpresa()) + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "HOJA_VIDA",
                accion,
                descripcion,
                request
        );
    }

    private String descripcionPersona(DatosPersonales persona) {
        String nombre = String.join(" ",
                valor(persona.getNombres()),
                valor(persona.getPrimerApellido()),
                valor(persona.getSegundoApellido())
        ).trim();
        return "titular " + nombre + ", documento " + valor(persona.getDocumento());
    }

    private static String valor(String dato) {
        return dato == null ? "" : dato.trim();
    }

    private void validarAcceso(String permiso) {

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(idUsuario);

        accessValidator.validarAcceso(
                usuarioActual,
                permiso
        );
    }
}