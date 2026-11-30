package co.assip.erp.cartera.originacion.financiero;

import co.assip.erp.cartera.originacion.financiero.dto.SolicitudFinancieroDTO;
import co.assip.erp.cartera.originacion.financiero.dto.SolicitudFinancieroDetalleDTO;
import co.assip.erp.cartera.originacion.financiero.dto.SolicitudFinancieroGuardarRequestDTO;
import co.assip.erp.cartera.originacion.solicitudes.SolicitudCreditoService;
import co.assip.erp.cartera.originacion.solicitudes.dto.SolicitudCreditoDetalleDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/originacion/financiero")
public class SolicitudFinancieroController {

    private static final String PERMISO_VIEW =
            "CARTERA_ORIGINACION_VIEW";

    private static final String PERMISO_EDIT =
            "CARTERA_ORIGINACION_EDIT";

    // =========================================================
    // DEPENDENCIAS
    // =========================================================

    private final SolicitudFinancieroService service;
    private final SolicitudCreditoService solicitudCreditoService;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // LISTAR FINANCIEROS DE LA SOLICITUD
    // =========================================================

    @GetMapping("/solicitud/{idSolicitudCredito}")
    public ResponseEntity<List<SolicitudFinancieroDTO>> listarPorSolicitud(
            @PathVariable Integer idSolicitudCredito
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.listarPorSolicitud(
                        idSolicitudCredito
                )
        );
    }

    // =========================================================
    // CONSULTAR FINANCIERO DE UN DEUDOR
    // =========================================================

    @GetMapping("/deudor/{idSolicitudDeudor}")
    public ResponseEntity<SolicitudFinancieroDetalleDTO> buscarPorDeudor(
            @PathVariable Integer idSolicitudDeudor
    ) {

        validarConsulta();

        return service.buscarPorDeudor(
                        idSolicitudDeudor
                )
                .map(ResponseEntity::ok)
                .orElseGet(
                        () ->
                                ResponseEntity
                                        .notFound()
                                        .build()
                );
    }

    // =========================================================
    // GUARDAR / REFRESCAR FOTOGRAFÍA FINANCIERA
    // =========================================================

    @PostMapping("/guardar")
    public ResponseEntity<SolicitudFinancieroDetalleDTO> guardar(
            @RequestBody SolicitudFinancieroGuardarRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarEdicion();

        // El servicio valida, bloquea y evita escrituras sin cambios.
        // La lectura previa sirve exclusivamente para identificar la actuación.
        SolicitudFinancieroDetalleDTO anterior = service.buscarPorDeudor(
                request.getIdSolicitudDeudor()
        ).orElse(null);

        SolicitudFinancieroDetalleDTO actual = service.guardar(request);

        boolean nuevo = anterior == null
                || anterior.getIdSolicitudDeudorFinanciero() == null;
        String cambios = SolicitudFinancieroCambios.describirCambios(anterior, actual);

        if (nuevo || !cambios.isEmpty()) {
            SolicitudCreditoDetalleDTO solicitud = solicitudCreditoService
                    .buscarPorId(actual.getIdSolicitudCredito())
                    .orElseThrow(() -> new IllegalStateException(
                            "No se encontró la solicitud para auditoría financiera."));

            String accion = nuevo
                    ? "REGISTRAR INFORMACION FINANCIERA DE SOLICITUD DE CREDITO"
                    : "MODIFICAR INFORMACION FINANCIERA DE SOLICITUD DE CREDITO";

            String descripcion = accion
                    + ": solicitud=" + solicitud.getNumeroSolicitud()
                    + "; cédula titular=" + solicitud.getDocumento()
                    + "; nombre titular=" + solicitud.getNombreCompleto()
                    + "; cédula deudor=" + actual.getDocumento()
                    + "; nombre deudor=" + actual.getNombreCompleto()
                    + "; tipo deudor=" + actual.getTipoDeudor()
                    + "; cambios=" + (cambios.isEmpty() ? "registro inicial" : cambios) + ".";

            logEventoService.registrarEvento(
                    usuarioSesionService.idUsuario(),
                    "CARTERA",
                    accion,
                    descripcion,
                    httpRequest
            );
        }

        return ResponseEntity.ok(actual);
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

    private Usuario usuarioActual() {

        Usuario usuarioActual = new Usuario();

        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        return usuarioActual;
    }
}