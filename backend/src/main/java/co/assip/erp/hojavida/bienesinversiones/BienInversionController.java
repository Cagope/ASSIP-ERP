package co.assip.erp.hojavida.bienesinversiones;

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
 * Bienes Inversiones
 * ============================================================
 */
@RestController
@RequestMapping("/hoja-vida/bienes-inversiones")
public class BienInversionController {

    private static final String PERMISO_VIEW =
            "HOJAVIDA_BIENES_VIEW";

    private static final String PERMISO_EDIT =
            "HOJAVIDA_BIENES_EDIT";

    private final BienInversionService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final DatosPersonalesService datosPersonalesService;
    private final LogEventoService logEventoService;

    public BienInversionController(
            BienInversionService service,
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
    public ResponseEntity<List<BienInversion>> listarPorPersona(
            @PathVariable Long idDatosPersonal
    ) {

        validarAcceso(PERMISO_VIEW);

        List<BienInversion> lista =
                service.listarPorPersona(idDatosPersonal);

        if (lista.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(lista);
    }

    @GetMapping("/{idBien}")
    public ResponseEntity<BienInversion> buscarPorIdBien(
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
    public ResponseEntity<BienInversion> registrar(
            @RequestBody BienInversion dto,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        BienInversion respuesta =
                service.registrarBienInversion(dto);

        registrarAuditoria("CREAR BIEN INVERSIÓN", respuesta, request);
        return ResponseEntity.ok(respuesta);
    }

    @PutMapping("/{idBien}")
    public ResponseEntity<BienInversion> actualizar(
            @PathVariable Long idBien,
            @RequestBody BienInversion dto,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<BienInversion> actualizado = service.actualizarBienInversion(idBien, dto);
        actualizado.ifPresent(bien -> registrarAuditoria("MODIFICAR BIEN INVERSIÓN", bien, request));
        return actualizado.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{idBien}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long idBien,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Optional<BienInversion> anterior = service.buscarPorIdBien(idBien);
        if (anterior.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        boolean eliminado =
                service.eliminarBienInversion(idBien);

        if (!eliminado) {
            return ResponseEntity.notFound().build();
        }

        registrarAuditoria("ELIMINAR BIEN INVERSIÓN", anterior.get(), request);
        return ResponseEntity.noContent().build();
    }

    // ============================================================
    // AUDITORÍA FUNCIONAL
    // ============================================================

    private void registrarAuditoria(String accion, BienInversion bien, HttpServletRequest request) {
        Long idPersona = bien.getIdDatosPersonal();
        String titular = "persona con identificador " + idPersona;
        if (idPersona != null && idPersona > 0 && idPersona <= Integer.MAX_VALUE) {
            titular = datosPersonalesService.buscarPorId(idPersona.intValue())
                    .map(this::identificarTitular)
                    .orElse(titular);
        }

        String descripcion = accion + " del titular " + titular
                + "; tipo " + valor(bien.getNombreTipoInversion())
                + "; entidad " + valor(bien.getEntidad())
                + "; título " + valor(bien.getNumeroTitulo())
                + ".";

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