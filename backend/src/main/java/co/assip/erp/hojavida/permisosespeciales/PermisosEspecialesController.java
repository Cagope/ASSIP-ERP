package co.assip.erp.hojavida.permisosespeciales;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.hojavida.datos_personales.DatosPersonales;
import co.assip.erp.hojavida.datos_personales.DatosPersonalesRepository;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Controlador REST — Permisos Especiales
 * Esquema: hoja_vida
 *
 * Seguridad:
 * - Consulta: HOJAVIDA_PROTECCION_VIEW
 * - Escritura: HOJAVIDA_PROTECCION_EDIT
 *
 * Cada permiso (llamadas, sms, emails, cartas, redes) tiene
 * una fecha asociada de otorgamiento o cambio.
 */
@RestController
@RequestMapping("/hoja-vida/permisos-especiales")
public class PermisosEspecialesController {

    private static final String PERMISO_VIEW =
            "HOJAVIDA_PROTECCION_VIEW";

    private static final String PERMISO_EDIT =
            "HOJAVIDA_PROTECCION_EDIT";

    private final PermisosEspecialesRepository repository;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final DatosPersonalesRepository datosPersonalesRepository;

    public PermisosEspecialesController(
            PermisosEspecialesRepository repository,
            UsuarioSesionService usuarioSesionService,
            AccessValidator accessValidator,
            LogEventoService logEventoService,
            DatosPersonalesRepository datosPersonalesRepository
    ) {
        this.repository = repository;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
        this.datosPersonalesRepository = datosPersonalesRepository;
    }

    // ==========================================================
    // LISTAR TODOS
    // ==========================================================

    @GetMapping
    public ResponseEntity<List<PermisosEspeciales>> listar() {

        validarAcceso(PERMISO_VIEW);

        return ResponseEntity.ok(
                repository.findAll()
        );
    }

    // ==========================================================
    // OBTENER POR ID
    // ==========================================================

    @GetMapping("/{id}")
    public ResponseEntity<PermisosEspeciales> obtener(
            @PathVariable Integer id
    ) {

        validarAcceso(PERMISO_VIEW);

        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(
                        ResponseEntity.notFound().build()
                );
    }

    // ==========================================================
    // OBTENER POR ID DE PERSONA
    // ==========================================================

    @GetMapping("/persona/{idDatosPersonal}")
    public ResponseEntity<PermisosEspeciales> obtenerPorPersona(
            @PathVariable Integer idDatosPersonal
    ) {

        validarAcceso(PERMISO_VIEW);

        return repository
                .findByIdDatosPersonal(idDatosPersonal)
                .map(ResponseEntity::ok)
                .orElse(
                        ResponseEntity.notFound().build()
                );
    }

    // ==========================================================
    // CREAR NUEVO REGISTRO
    // ==========================================================

    @PostMapping
    public ResponseEntity<PermisosEspeciales> crear(
            @RequestBody PermisosEspeciales permiso,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        // Verificar duplicado (1:1 con persona)
        if (
                repository
                        .findByIdDatosPersonal(
                                permiso.getIdDatosPersonal()
                        )
                        .isPresent()
        ) {
            return ResponseEntity.badRequest().build();
        }

        LocalDate hoy = LocalDate.now();

        if (Boolean.TRUE.equals(
                permiso.getRecibeLlamadas()
        )) {
            permiso.setFechaLlamadas(hoy);
        }

        if (Boolean.TRUE.equals(
                permiso.getRecibeMsm()
        )) {
            permiso.setFechaSms(hoy);
        }

        if (Boolean.TRUE.equals(
                permiso.getRecibeEmails()
        )) {
            permiso.setFechaEmails(hoy);
        }

        if (Boolean.TRUE.equals(
                permiso.getRecibeCartas()
        )) {
            permiso.setFechaCartas(hoy);
        }

        if (Boolean.TRUE.equals(
                permiso.getRecibeRedesSociales()
        )) {
            permiso.setFechaRedes(hoy);
        }

        PermisosEspeciales nuevo =
                repository.save(permiso);

        registrarAuditoria("CREAR PERMISOS ESPECIALES", nuevo.getIdDatosPersonal(), request);
        return ResponseEntity.ok(nuevo);
    }

    // ==========================================================
    // ACTUALIZAR REGISTRO
    // ==========================================================

    @PutMapping("/{id}")
    public ResponseEntity<PermisosEspeciales> actualizar(
            @PathVariable Integer id,
            @RequestBody PermisosEspeciales permiso,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        return repository.findById(id)
                .map(existente -> {

                    LocalDate hoy = LocalDate.now();

                    // Actualizar fechas solo si el valor
                    // del permiso cambió.

                    if (
                            !permiso
                                    .getRecibeLlamadas()
                                    .equals(
                                            existente
                                                    .getRecibeLlamadas()
                                    )
                    ) {
                        permiso.setFechaLlamadas(hoy);
                    } else {
                        permiso.setFechaLlamadas(
                                existente.getFechaLlamadas()
                        );
                    }

                    if (
                            !permiso
                                    .getRecibeMsm()
                                    .equals(
                                            existente
                                                    .getRecibeMsm()
                                    )
                    ) {
                        permiso.setFechaSms(hoy);
                    } else {
                        permiso.setFechaSms(
                                existente.getFechaSms()
                        );
                    }

                    if (
                            !permiso
                                    .getRecibeEmails()
                                    .equals(
                                            existente
                                                    .getRecibeEmails()
                                    )
                    ) {
                        permiso.setFechaEmails(hoy);
                    } else {
                        permiso.setFechaEmails(
                                existente.getFechaEmails()
                        );
                    }

                    if (
                            !permiso
                                    .getRecibeCartas()
                                    .equals(
                                            existente
                                                    .getRecibeCartas()
                                    )
                    ) {
                        permiso.setFechaCartas(hoy);
                    } else {
                        permiso.setFechaCartas(
                                existente.getFechaCartas()
                        );
                    }

                    if (
                            !permiso
                                    .getRecibeRedesSociales()
                                    .equals(
                                            existente
                                                    .getRecibeRedesSociales()
                                    )
                    ) {
                        permiso.setFechaRedes(hoy);
                    } else {
                        permiso.setFechaRedes(
                                existente.getFechaRedes()
                        );
                    }

                    // Mantener datos de auditoría
                    permiso.setIdPermisoEspecial(id);
                    permiso.setFechaCreacion(
                            existente.getFechaCreacion()
                    );

                    PermisosEspeciales guardado = repository.save(permiso);
                    registrarAuditoria("MODIFICAR PERMISOS ESPECIALES", guardado.getIdDatosPersonal(), request);
                    return ResponseEntity.ok(guardado);
                })
                .orElse(
                        ResponseEntity.notFound().build()
                );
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

        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        Integer idDatosPersonal = repository.findById(id)
                .map(PermisosEspeciales::getIdDatosPersonal)
                .orElse(null);
        repository.deleteById(id);
        registrarAuditoria("ELIMINAR PERMISOS ESPECIALES", idDatosPersonal, request);

        return ResponseEntity.noContent().build();
    }

    // ==========================================================
    // SEGURIDAD
    // ==========================================================

    // Auditoría funcional: identifica al titular, sin registrar sus preferencias de comunicación.
    private void registrarAuditoria(String accion, Integer idDatosPersonal, HttpServletRequest request) {
        String titular = idDatosPersonal == null
                ? "persona no identificada"
                : datosPersonalesRepository.findById(idDatosPersonal)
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

    private static String valor(String texto) {
        return texto == null ? "" : texto.trim();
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