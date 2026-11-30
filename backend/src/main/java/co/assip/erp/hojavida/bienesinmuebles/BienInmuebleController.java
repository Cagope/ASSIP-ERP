package co.assip.erp.hojavida.bienesinmuebles;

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
 * ============================================================
 * Bienes Inmuebles
 * ============================================================
 */
@RestController
@RequestMapping("/hoja-vida/bienes-inmuebles")
public class BienInmuebleController {

    private static final String PERMISO_VIEW =
            "HOJAVIDA_BIENES_VIEW";

    private static final String PERMISO_EDIT =
            "HOJAVIDA_BIENES_EDIT";

    private final BienInmuebleService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final DatosPersonalesService datosPersonalesService;
    private final LogEventoService logEventoService;

    public BienInmuebleController(
            BienInmuebleService service,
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

    // ============================================================
    // CONSULTAS
    // ============================================================

    @GetMapping("/persona/{idDatosPersonal}")
    public ResponseEntity<List<BienInmueble>> listarPorPersona(
            @PathVariable Long idDatosPersonal
    ) {

        validarAcceso(PERMISO_VIEW);

        List<BienInmueble> lista =
                service.listarPorPersona(idDatosPersonal);

        if (lista.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(lista);
    }

    @GetMapping("/{idBien}")
    public ResponseEntity<BienInmueble> buscarPorIdBien(
            @PathVariable Long idBien
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.buscarPorIdBien(idBien)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ============================================================
    // PROCESOS
    // ============================================================

    @PostMapping
    public ResponseEntity<BienInmueble> registrar(
            @RequestBody BienInmueble dto,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        BienInmueble respuesta =
                service.registrarBienInmueble(dto);

        registrarAuditoria("CREAR BIEN INMUEBLE", respuesta, request);
        return ResponseEntity.ok(respuesta);
    }

    @PutMapping("/{idBien}")
    public ResponseEntity<BienInmueble> actualizar(
            @PathVariable Long idBien,
            @RequestBody BienInmueble dto,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<BienInmueble> actualizado = service.actualizarBienInmueble(idBien, dto);
        actualizado.ifPresent(bien -> registrarAuditoria("MODIFICAR BIEN INMUEBLE", bien, request));
        return actualizado.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{idBien}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long idBien,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<BienInmueble> anterior = service.buscarPorIdBien(idBien);
        if (anterior.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        boolean eliminado =
                service.eliminarBienInmueble(idBien);

        if (!eliminado) {
            return ResponseEntity.notFound().build();
        }

        registrarAuditoria("ELIMINAR BIEN INMUEBLE", anterior.get(), request);
        return ResponseEntity.noContent().build();
    }

    // ============================================================
    // AUDITORÍA FUNCIONAL
    // ============================================================

    private void registrarAuditoria(String accion, BienInmueble bien, HttpServletRequest request) {
        Long idPersona = bien.getIdDatosPersonal();
        String titular = "persona con identificador " + idPersona;
        if (idPersona != null && idPersona > 0 && idPersona <= Integer.MAX_VALUE) {
            titular = datosPersonalesService.buscarPorId(idPersona.intValue())
                    .map(this::identificarTitular)
                    .orElse(titular);
        }

        String tipo = valor(bien.getNombreTipoInmueble());
        String descripcion = accion + " del titular " + titular
                + (tipo.isEmpty() ? "" : "; tipo de inmueble " + tipo) + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(), "HOJA_VIDA", accion, descripcion, request
        );
    }

    private String identificarTitular(DatosPersonales persona) {
        String nombre = String.join(" ", valor(persona.getNombres()),
                valor(persona.getPrimerApellido()), valor(persona.getSegundoApellido())).trim();
        return nombre + ", documento " + valor(persona.getDocumento());
    }

    private static String valor(String texto) {
        return texto == null ? "" : texto.trim();
    }

    // ============================================================
    // SEGURIDAD
    // ============================================================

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