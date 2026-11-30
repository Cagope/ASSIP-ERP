package co.assip.erp.hojavida.residencia_fiscal;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.hojavida.datos_personales.DatosPersonalesService;
import co.assip.erp.hojavida.datos_personales.DatosPersonales;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

/**
 * Controlador REST — Residencia Fiscal
 *
 * Endpoint base:
 * /api/v1/hoja-vida/residencia-fiscal
 *
 * Seguridad:
 * - Consulta: HOJAVIDA_FISCAL_VIEW
 * - Creación, actualización y eliminación:
 *   HOJAVIDA_FISCAL_EDIT
 */
@RestController
@RequestMapping("/hoja-vida/residencia-fiscal")
public class ResidenciaFiscalController {

    private static final String PERMISO_VIEW =
            "HOJAVIDA_FISCAL_VIEW";

    private static final String PERMISO_EDIT =
            "HOJAVIDA_FISCAL_EDIT";

    private final ResidenciaFiscalService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final DatosPersonalesService datosPersonalesService;
    private final LogEventoService logEventoService;

    public ResidenciaFiscalController(
            ResidenciaFiscalService service,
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

    // ==========================================================
    // LISTAR TODOS
    // ==========================================================

    @GetMapping
    public ResponseEntity<List<ResidenciaFiscal>> listar() {

        validarAcceso(PERMISO_VIEW);

        return ResponseEntity.ok(
                service.listar()
        );
    }

    // ==========================================================
    // OBTENER POR ID
    // ==========================================================

    @GetMapping("/{id}")
    public ResponseEntity<ResidenciaFiscal> obtener(
            @PathVariable Long id
    ) {

        validarAcceso(PERMISO_VIEW);

        return service
                .buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ==========================================================
    // OBTENER POR PERSONA
    // ==========================================================

    @GetMapping("/persona/{idDatosPersonal}")
    public ResponseEntity<ResidenciaFiscal> obtenerPorPersona(
            @PathVariable Integer idDatosPersonal
    ) {

        validarAcceso(PERMISO_VIEW);

        return service
                .buscarPorPersona(idDatosPersonal)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ==========================================================
    // CREAR
    // ==========================================================

    @PostMapping
    public ResponseEntity<ResidenciaFiscal> crear(
            @RequestBody ResidenciaFiscal residenciaFiscal,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        ResidenciaFiscal creada = service.crear(residenciaFiscal);
        registrarAuditoria("CREAR RESIDENCIA FISCAL", creada.getIdDatosPersonal(), request);
        return ResponseEntity.ok(creada);
    }

    // ==========================================================
    // ACTUALIZAR
    // ==========================================================

    @PutMapping("/{id}")
    public ResponseEntity<ResidenciaFiscal> actualizar(
            @PathVariable Long id,
            @RequestBody ResidenciaFiscal residenciaFiscal,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<ResidenciaFiscal> actualizada = service.actualizar(id, residenciaFiscal);
        actualizada.ifPresent(registro ->
                registrarAuditoria("MODIFICAR RESIDENCIA FISCAL", registro.getIdDatosPersonal(), request)
        );
        return actualizada.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ==========================================================
    // ELIMINAR
    // ==========================================================

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<ResidenciaFiscal> anterior = service.buscarPorId(id);
        if (anterior.isEmpty() || !service.eliminar(id)) {
            return ResponseEntity.notFound().build();
        }

        registrarAuditoria("ELIMINAR RESIDENCIA FISCAL", anterior.get().getIdDatosPersonal(), request);
        return ResponseEntity.noContent().build();
    }

    // ==========================================================
    // SEGURIDAD
    // ==========================================================

    /** Registra una operación sin exponer datos tributarios sensibles. */
    private void registrarAuditoria(
            String accion,
            Integer idDatosPersonal,
            HttpServletRequest request
    ) {
        String titular = datosPersonalesService.buscarPorId(idDatosPersonal)
                .map(this::identificarTitular)
                .orElse("persona con identificador " + idDatosPersonal);

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "HOJA_VIDA",
                accion,
                accion + " del titular " + titular + ".",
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

    private static String valor(String dato) {
        return dato == null ? "" : dato.trim();
    }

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