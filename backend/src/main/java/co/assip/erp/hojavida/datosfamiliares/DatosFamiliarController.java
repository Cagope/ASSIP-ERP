package co.assip.erp.hojavida.datosfamiliares;

import co.assip.erp.hojavida.datos_personales.DatosPersonales;
import co.assip.erp.hojavida.datos_personales.DatosPersonalesService;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

/**
 * 🧭 Controlador REST — Gestión de Datos Familiares
 *
 * Endpoint base: /api/v1/hoja-vida/datos-familiares
 *
 * Seguridad:
 *  - GET                 → HOJAVIDA_PERSONA_VIEW
 *  - POST / PUT / DELETE → HOJAVIDA_PERSONA_EDIT
 */
@RestController
@RequestMapping("/hoja-vida/datos-familiares")
public class DatosFamiliarController {

    private static final String PERMISO_VIEW =
            "HOJAVIDA_PERSONA_VIEW";

    private static final String PERMISO_EDIT =
            "HOJAVIDA_PERSONA_EDIT";

    private final DatosFamiliarService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final DatosPersonalesService datosPersonalesService;
    private final LogEventoService logEventoService;

    public DatosFamiliarController(
            DatosFamiliarService service,
            UsuarioSesionService usuarioSesionService,
            AccessValidator accessValidator,
            DatosPersonalesService datosPersonalesService,
            LogEventoService logEventoService
    ) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.datosPersonalesService = datosPersonalesService;
        this.logEventoService = logEventoService;
    }

    // =========================================================
    // CONSULTAS
    // =========================================================

    @GetMapping
    public List<DatosFamiliar> listar() {

        validarAcceso(PERMISO_VIEW);

        return service.listar();
    }

    @GetMapping("/{id}")
    public ResponseEntity<DatosFamiliar> buscarPorId(
            @PathVariable Integer id
    ) {

        validarAcceso(PERMISO_VIEW);

        Optional<DatosFamiliar> item =
                service.buscarPorId(id);

        return item
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/persona/{id}")
    public ResponseEntity<List<DatosFamiliar>> listarPorPersona(
            @PathVariable Integer id
    ) {

        validarAcceso(PERMISO_VIEW);

        List<DatosFamiliar> lista =
                service.listarPorPersona(id);

        if (lista.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(lista);
    }

    @GetMapping("/parentesco/{codigo}")
    public ResponseEntity<List<DatosFamiliar>> listarPorParentesco(
            @PathVariable String codigo
    ) {

        validarAcceso(PERMISO_VIEW);

        List<DatosFamiliar> lista =
                service.listarPorParentesco(codigo);

        if (lista.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(lista);
    }

    @GetMapping("/referencias")
    public ResponseEntity<List<DatosFamiliar>> listarReferencias() {

        validarAcceso(PERMISO_VIEW);

        List<DatosFamiliar> lista =
                service.listarReferencias();

        if (lista.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(lista);
    }

    // =========================================================
    // MODIFICACIONES
    // =========================================================

    @PostMapping
    public ResponseEntity<DatosFamiliar> crear(
            @RequestBody DatosFamiliar nuevo,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        DatosFamiliar guardado = service.crear(nuevo);
        registrarAuditoria("CREAR DATOS FAMILIARES", guardado, request);
        return ResponseEntity.ok(guardado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<DatosFamiliar> actualizar(
            @PathVariable Integer id,
            @RequestBody DatosFamiliar actualizado,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<DatosFamiliar> guardado = service.actualizar(id, actualizado);
        guardado.ifPresent(familiar ->
                registrarAuditoria("MODIFICAR DATOS FAMILIARES", familiar, request)
        );
        return guardado.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<DatosFamiliar> anterior = service.buscarPorId(id);
        if (anterior.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (service.eliminar(id)) {
            registrarAuditoria("ELIMINAR DATOS FAMILIARES", anterior.get(), request);
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.notFound().build();
    }

    // =========================================================
    // AUDITORÍA FUNCIONAL
    // =========================================================

    /** Identifica el familiar y el titular sin registrar información sensible. */
    private void registrarAuditoria(
            String accion,
            DatosFamiliar familiar,
            HttpServletRequest request
    ) {
        String titular = datosPersonalesService
                .buscarPorId(familiar.getIdDatosPersonal())
                .map(this::descripcionTitular)
                .orElse("titular no disponible (id persona "
                        + familiar.getIdDatosPersonal() + ")");

        String descripcion = accion + " de "
                + valor(familiar.getNombreDatosFamiliar())
                + ", parentesco " + valor(familiar.getCodigoParentesco())
                + ", asociado a " + titular + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "HOJA_VIDA",
                accion,
                descripcion,
                request
        );
    }

    private String descripcionTitular(DatosPersonales persona) {
        String nombre = (valor(persona.getNombres()) + " "
                + valor(persona.getPrimerApellido()) + " "
                + valor(persona.getSegundoApellido()))
                .trim().replaceAll("\\s+", " ");
        return nombre + ", documento " + valor(persona.getDocumento());
    }

    private static String valor(String texto) {
        return texto == null ? "" : texto.trim();
    }

    // =========================================================
    // SEGURIDAD
    // =========================================================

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