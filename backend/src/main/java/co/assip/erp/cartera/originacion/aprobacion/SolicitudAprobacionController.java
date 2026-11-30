package co.assip.erp.cartera.originacion.aprobacion;

import co.assip.erp.cartera.originacion.aprobacion.dto.SolicitudAprobacionActuacionDTO;
import co.assip.erp.cartera.originacion.aprobacion.dto.SolicitudAprobacionBandejaDTO;
import co.assip.erp.cartera.originacion.aprobacion.dto.SolicitudAprobacionDecisionDTO;
import co.assip.erp.cartera.originacion.aprobacion.dto.SolicitudAprobacionDecisionRequestDTO;
import co.assip.erp.cartera.originacion.aprobacion.dto.SolicitudAprobacionFotosDTO;
import co.assip.erp.cartera.originacion.solicitudes.SolicitudCreditoService;
import co.assip.erp.cartera.originacion.solicitudes.dto.SolicitudCreditoDetalleDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/originacion/aprobacion")
public class SolicitudAprobacionController {

    private static final String PERMISO_VIEW =
            "CARTERA_ORIGINACION_APROBACION_VIEW";

    private static final String PERMISO_EDIT =
            "CARTERA_ORIGINACION_EDIT";

    // =========================================================
    // DEPENDENCIAS
    // =========================================================

    private final SolicitudAprobacionService service;
    private final SolicitudAprobacionRepository repository;
    private final SolicitudCreditoService solicitudCreditoService;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // BANDEJA
    // =========================================================

    @GetMapping("/bandeja")
    public ResponseEntity<List<SolicitudAprobacionBandejaDTO>>
    listarBandeja() {

        validarConsulta();

        return ResponseEntity.ok(
                service.listarBandeja()
        );
    }

    // =========================================================
    // CATÁLOGO DE DECISIONES
    // =========================================================

    @GetMapping("/decisiones")
    public ResponseEntity<List<SolicitudAprobacionDecisionDTO>>
    listarDecisiones() {

        validarConsulta();

        return ResponseEntity.ok(
                service.listarDecisiones()
        );
    }

    // =========================================================
    // HISTORIAL DE APROBACIÓN
    // =========================================================

    @GetMapping("/{idSolicitudCredito}/historial")
    public ResponseEntity<List<SolicitudAprobacionActuacionDTO>>
    listarHistorial(
            @PathVariable Integer idSolicitudCredito
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.listarActuaciones(
                        idSolicitudCredito
                )
        );
    }

    // =========================================================
    // FOTOGRAFÍAS PARA APROBACIÓN
    // =========================================================

    @GetMapping("/{idSolicitudCredito}/fotos")
    public ResponseEntity<SolicitudAprobacionFotosDTO>
    obtenerFotos(
            @PathVariable Integer idSolicitudCredito
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.obtenerFotos(
                        idSolicitudCredito
                )
        );
    }

    // =========================================================
    // FOTOGRAFÍAS HISTÓRICAS DE UNA ACTUACIÓN
    // =========================================================

    @GetMapping("/{idSolicitudCredito}/actuaciones/{idSolicitudAprobacion}/fotos")
    public ResponseEntity<SolicitudAprobacionFotosDTO>
    obtenerFotosActuacion(
            @PathVariable Integer idSolicitudCredito,
            @PathVariable Integer idSolicitudAprobacion
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.obtenerFotosActuacion(
                        idSolicitudCredito,
                        idSolicitudAprobacion
                )
        );
    }

    // =========================================================
    // REGISTRAR DECISIÓN DEL ENTE APROBADOR
    // =========================================================

    @Transactional
    @PostMapping("/{idSolicitudCredito}/decision")
    public ResponseEntity<Integer> registrarDecision(
            @PathVariable Integer idSolicitudCredito,
            @RequestBody SolicitudAprobacionDecisionRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarAprobacion();

        // El servicio vuelve a validar la autorización después del bloqueo.
        // Estos datos solo se emplean para describir la actuación confirmada.
        SolicitudCreditoDetalleDTO solicitud = obtenerSolicitudAuditoria(idSolicitudCredito);
        Integer ente = repository.obtenerEnteActual(idSolicitudCredito)
                .orElseThrow(() -> new IllegalStateException(
                        "La solicitud no tiene ente aprobador pendiente."));
        String decision = request == null || request.getIdAprobacionDecision() == null
                ? "(no indicada)"
                : repository.buscarDecision(request.getIdAprobacionDecision())
                        .map(d -> d.getCodigoDecision())
                        .orElse("(no reconocida)");

        Integer idActuacion = service.registrarDecision(idSolicitudCredito, request);

        String accion = "REGISTRAR DECISION DE APROBACION DE SOLICITUD DE CREDITO";
        String descripcion = accion + ": " + identificacion(solicitud)
                + "; ente aprobador=" + nombreEnte(ente)
                + "; decisión=" + decision
                + "; concepto=" + valor(request.getConcepto())
                + "; número acta=" + valor(request.getNumeroActa())
                + "; fecha acta=" + (request.getFechaActa() == null
                        ? "(no registrada)" : request.getFechaActa())
                + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(), "CARTERA", accion,
                descripcion, httpRequest);

        return ResponseEntity.ok(idActuacion);
    }

    // =========================================================
    // GESTIONAR CONCEPTO VIGENTE - ASESOR
    // RETOMAR / FORMALIZAR / CERRAR
    // =========================================================

    @Transactional
    @PostMapping("/{idSolicitudCredito}/gestionar-concepto")
    public ResponseEntity<Void> gestionarConcepto(
            @PathVariable Integer idSolicitudCredito,
            @RequestBody Map<String, String> request,
            HttpServletRequest httpRequest
    ) {
        validarEdicion();

        SolicitudCreditoDetalleDTO solicitud = obtenerSolicitudAuditoria(idSolicitudCredito);
        String accionSolicitada = request == null ? null : request.get("accion");
        service.gestionarConcepto(idSolicitudCredito, accionSolicitada);

        String operacion = accionSolicitada.trim().toUpperCase(java.util.Locale.ROOT);
        String accion = switch (operacion) {
            case "RETOMAR" -> "RETOMAR SOLICITUD POR AJUSTES DE APROBACION";
            case "FORMALIZAR" -> "ENVIAR SOLICITUD A FORMALIZACION DESDE APROBACION";
            case "CERRAR" -> "CERRAR SOLICITUD POR CONCEPTO NO VIABLE";
            default -> throw new IllegalStateException("Acción de aprobación no reconocida.");
        };

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(), "CARTERA", accion,
                accion + ": " + identificacion(solicitud)
                        + "; acción=" + operacion + ".",
                httpRequest);

        return ResponseEntity.noContent().build();
    }

    // =========================================================
    // CONTEXTO FUNCIONAL PARA AUDITORÍA
    // =========================================================

    private SolicitudCreditoDetalleDTO obtenerSolicitudAuditoria(Integer idSolicitudCredito) {
        return solicitudCreditoService.buscarPorId(idSolicitudCredito)
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró la solicitud para registrar su auditoría."));
    }

    private String identificacion(SolicitudCreditoDetalleDTO solicitud) {
        return "solicitud=" + valor(solicitud.getNumeroSolicitud())
                + "; cédula titular=" + valor(solicitud.getDocumento())
                + "; nombre titular=" + valor(solicitud.getNombreCompleto());
    }

    private String nombreEnte(Integer ente) {
        return switch (ente) {
            case 1 -> "GERENCIA";
            case 2 -> "COMITE DE CREDITOS";
            case 3 -> "CONSEJO DE ADMINISTRACION";
            default -> "ENTE " + ente;
        };
    }

    private String valor(String dato) {
        return dato == null || dato.isBlank() ? "(no registrado)" : dato.trim();
    }

    // =========================================================
    // SEGURIDAD
    // =========================================================

    private void validarConsulta() {

        accessValidator.validarAcceso(
                usuarioActual(),
                PERMISO_VIEW
        );
    }

    private void validarEdicion() {

        accessValidator.validarAcceso(
                usuarioActual(),
                PERMISO_EDIT
        );
    }

    private void validarAprobacion() {

        // El servicio valida el permiso específico del ente actual
        // después de bloquear la solicitud.
        validarConsulta();
    }

    private Usuario usuarioActual() {

        Usuario usuarioActual = new Usuario();

        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        return usuarioActual;
    }
}