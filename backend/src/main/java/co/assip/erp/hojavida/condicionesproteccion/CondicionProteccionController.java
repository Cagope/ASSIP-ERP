package co.assip.erp.hojavida.condicionesproteccion;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.hojavida.datos_personales.DatosPersonales;
import co.assip.erp.hojavida.datos_personales.DatosPersonalesRepository;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Controlador REST — Condiciones de Protección
 * ------------------------------------------------------------
 * Ruta base:
 * /hoja-vida/condiciones-proteccion
 */
@RestController
@RequestMapping("/hoja-vida/condiciones-proteccion")
public class CondicionProteccionController {

    private static final String PERMISO_VIEW =
            "HOJAVIDA_PROTECCION_VIEW";

    private static final String PERMISO_EDIT =
            "HOJAVIDA_PROTECCION_EDIT";

    private final CondicionProteccionService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final DatosPersonalesRepository datosPersonalesRepository;

    public CondicionProteccionController(
            CondicionProteccionService service,
            UsuarioSesionService usuarioSesionService,
            AccessValidator accessValidator,
            LogEventoService logEventoService,
            DatosPersonalesRepository datosPersonalesRepository
    ) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
        this.datosPersonalesRepository = datosPersonalesRepository;
    }

    /**
     * Lista todos los registros.
     *
     * GET /hoja-vida/condiciones-proteccion
     */
    @GetMapping
    public ResponseEntity<List<CondicionProteccion>> listar() {

        validarAcceso(PERMISO_VIEW);

        return ResponseEntity.ok(
                service.listar()
        );
    }

    /**
     * Busca un registro por ID.
     *
     * GET /hoja-vida/condiciones-proteccion/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<CondicionProteccion> buscarPorId(
            @PathVariable("id") Long idCondicionProteccion
    ) {

        validarAcceso(PERMISO_VIEW);

        CondicionProteccion condicion = service
                .buscarPorId(idCondicionProteccion)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró el registro de condiciones de protección."
                ));

        return ResponseEntity.ok(condicion);
    }

    /**
     * Busca las condiciones de protección de una persona.
     *
     * GET /hoja-vida/condiciones-proteccion/persona/{idDatosPersonal}
     */
    @GetMapping("/persona/{idDatosPersonal}")
    public ResponseEntity<CondicionProteccion> buscarPorPersona(
            @PathVariable Integer idDatosPersonal
    ) {

        validarAcceso(PERMISO_VIEW);

        CondicionProteccion condicion = service
                .buscarPorPersona(idDatosPersonal)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "La persona no tiene registradas condiciones de protección."
                ));

        return ResponseEntity.ok(condicion);
    }

    /**
     * Crea un nuevo registro.
     *
     * POST /hoja-vida/condiciones-proteccion
     */
    @PostMapping
    public ResponseEntity<CondicionProteccion> crear(
            @RequestBody CondicionProteccion condicion,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        CondicionProteccion creado =
                service.crear(condicion);

        registrarAuditoria("CREAR CONDICIONES DE PROTECCION", creado.getIdDatosPersonal(), request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(creado);
    }

    /**
     * Actualiza un registro existente.
     *
     * PUT /hoja-vida/condiciones-proteccion/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<CondicionProteccion> actualizar(
            @PathVariable("id") Long idCondicionProteccion,
            @RequestBody CondicionProteccion condicion,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        CondicionProteccion actualizado =
                service.actualizar(
                        idCondicionProteccion,
                        condicion
                );

        registrarAuditoria("MODIFICAR CONDICIONES DE PROTECCION", actualizado.getIdDatosPersonal(), request);
        return ResponseEntity.ok(actualizado);
    }

    /**
     * Elimina un registro.
     *
     * DELETE /hoja-vida/condiciones-proteccion/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable("id") Long idCondicionProteccion,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        // Conservar el titular antes de eliminar el registro.
        CondicionProteccion anterior = service.buscarPorId(idCondicionProteccion)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró el registro de condiciones de protección."
                ));
        Integer idDatosPersonal = anterior.getIdDatosPersonal();
        service.eliminar(idCondicionProteccion);
        registrarAuditoria("ELIMINAR CONDICIONES DE PROTECCION", idDatosPersonal, request);

        return ResponseEntity.noContent().build();
    }

    // =========================================================
    // SEGURIDAD
    // =========================================================

    /** Registra la actuación funcional sin divulgar las condiciones protegidas. */
    private void registrarAuditoria(String accion, Integer idDatosPersonal, HttpServletRequest request) {
        String identificacion = datosPersonalesRepository.findById(idDatosPersonal)
                .map(this::identificarTitular)
                .orElse("persona con identificador " + idDatosPersonal);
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