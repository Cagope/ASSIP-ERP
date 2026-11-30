package co.assip.erp.hojavida.sarlaft;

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

/**
 * Controlador REST — SARLAFT
 *
 * Endpoint base:
 * /api/v1/hoja-vida/sarlaft
 *
 * Seguridad:
 * - Consulta: HOJAVIDA_SARLAFT_VIEW
 * - Creación, actualización y eliminación:
 *   HOJAVIDA_SARLAFT_EDIT
 */
@RestController
@RequestMapping("/hoja-vida/sarlaft")
public class SarlaftController {

    private static final String PERMISO_VIEW =
            "HOJAVIDA_SARLAFT_VIEW";

    private static final String PERMISO_EDIT =
            "HOJAVIDA_SARLAFT_EDIT";

    private final SarlaftService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final DatosPersonalesService datosPersonalesService;

    public SarlaftController(
            SarlaftService service,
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
    // LISTAR TODOS
    // ==========================================================

    @GetMapping
    public ResponseEntity<List<Sarlaft>> listar() {

        validarAcceso(PERMISO_VIEW);

        List<Sarlaft> lista = service.listar();

        return ResponseEntity.ok(lista);
    }

    // ==========================================================
    // OBTENER POR ID
    // ==========================================================

    @GetMapping("/{id}")
    public ResponseEntity<Sarlaft> obtener(
            @PathVariable Integer id
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ==========================================================
    // OBTENER POR ID DE PERSONA
    // ==========================================================

    @GetMapping("/persona/{idDatosPersonal}")
    public ResponseEntity<Sarlaft> obtenerPorPersona(
            @PathVariable Integer idDatosPersonal
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.buscarPorPersona(idDatosPersonal)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ==========================================================
    // CREAR NUEVO REGISTRO
    // ==========================================================

    @PostMapping
    public ResponseEntity<Sarlaft> crear(
            @RequestBody Sarlaft sarlaft,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        try {
            Sarlaft creado =
                    service.crear(sarlaft);

            registrarAuditoria("CREAR DATOS SARLAFT", creado, request);
            return ResponseEntity.ok(creado);

        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    // ==========================================================
    // ACTUALIZAR REGISTRO EXISTENTE
    // ==========================================================

    @PutMapping("/{id}")
    public ResponseEntity<Sarlaft> actualizar(
            @PathVariable Integer id,
            @RequestBody Sarlaft sarlaft,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        var guardado = service.actualizar(id, sarlaft);
        guardado.ifPresent(dato ->
                registrarAuditoria("MODIFICAR DATOS SARLAFT", dato, request)
        );
        return guardado.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ==========================================================
    // ELIMINAR REGISTRO
    // ==========================================================

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        var anterior = service.buscarPorId(id);
        if (anterior.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (service.eliminar(id)) {
            registrarAuditoria("ELIMINAR DATOS SARLAFT", anterior.get(), request);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    /** Registra solo la actuación y la identidad del titular, sin datos sensibles SARLAFT. */
    private void registrarAuditoria(String accion, Sarlaft dato, HttpServletRequest request) {
        String identificacion = datosPersonalesService.buscarPorId(dato.getIdDatosPersonal())
                .map(this::identificarTitular)
                .orElse("persona con identificador interno " + dato.getIdDatosPersonal());

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "HOJA_VIDA",
                accion,
                accion + " del titular " + identificacion + ".",
                request
        );
    }

    private String identificarTitular(DatosPersonales persona) {
        String nombre = String.join(" ",
                valor(persona.getNombres()),
                valor(persona.getPrimerApellido()),
                valor(persona.getSegundoApellido())
        ).trim();
        return nombre + ", documento " + valor(persona.getDocumento());
    }

    private static String valor(String texto) {
        return texto == null ? "" : texto.trim();
    }

    // ==========================================================
    // SEGURIDAD
    // ==========================================================

    private void validarAcceso(String permiso) {

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        Usuario usuarioActual =
                new Usuario();

        usuarioActual.setIdUsuario(idUsuario);

        accessValidator.validarAcceso(
                usuarioActual,
                permiso
        );
    }
}