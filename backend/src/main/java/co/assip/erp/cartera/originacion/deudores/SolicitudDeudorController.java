package co.assip.erp.cartera.originacion.deudores;

import co.assip.erp.cartera.originacion.deudores.dto.SolicitudDeudorAgregarRequestDTO;
import co.assip.erp.cartera.originacion.deudores.dto.SolicitudDeudorDTO;
import co.assip.erp.cartera.originacion.deudores.dto.SolicitudDeudorDetalleDTO;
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
@RequestMapping("/cartera/originacion/deudores")
public class SolicitudDeudorController {

    private static final String PERMISO_VIEW =
            "CARTERA_ORIGINACION_VIEW";

    private static final String PERMISO_EDIT =
            "CARTERA_ORIGINACION_EDIT";

    // =========================================================
    // DEPENDENCIAS
    // =========================================================

    private final SolicitudDeudorService service;
    private final SolicitudCreditoService solicitudCreditoService;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // LISTAR DEUDORES DE UNA SOLICITUD
    // =========================================================

    @GetMapping("/solicitud/{idSolicitudCredito}")
    public ResponseEntity<List<SolicitudDeudorDTO>> listarPorSolicitud(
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
    // CONSULTAR DEUDOR
    // =========================================================

    @GetMapping("/{idSolicitudDeudor}")
    public ResponseEntity<SolicitudDeudorDetalleDTO> buscarPorId(
            @PathVariable Integer idSolicitudDeudor
    ) {

        validarConsulta();

        return service.buscarPorId(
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
    // AGREGAR CODEUDOR
    // =========================================================

    @PostMapping("/agregar")
    public ResponseEntity<SolicitudDeudorDetalleDTO> agregarCodeudor(
            @RequestBody SolicitudDeudorAgregarRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarEdicion();

        SolicitudDeudorDetalleDTO codeudor = service.agregarCodeudor(request);
        SolicitudCreditoDetalleDTO solicitud = obtenerSolicitud(codeudor.getIdSolicitudCredito());

        String descripcion = "AGREGAR CODEUDOR A SOLICITUD DE CREDITO: solicitud="
                + solicitud.getNumeroSolicitud()
                + "; cédula titular=" + solicitud.getDocumento()
                + "; nombre titular=" + solicitud.getNombreCompleto()
                + "; cédula codeudor=" + codeudor.getDocumento()
                + "; nombre codeudor=" + codeudor.getNombreCompleto() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CARTERA",
                "AGREGAR CODEUDOR A SOLICITUD DE CREDITO",
                descripcion,
                httpRequest
        );

        return ResponseEntity.ok(codeudor);
    }

    // =========================================================
    // RETIRAR CODEUDOR
    // =========================================================

    @DeleteMapping("/{idSolicitudDeudor}")
    public ResponseEntity<Void> retirarCodeudor(
            @PathVariable Integer idSolicitudDeudor,
            HttpServletRequest httpRequest
    ) {

        validarEdicion();

        // Conservar la identificación antes de eliminar la vinculación.
        SolicitudDeudorDetalleDTO codeudor = service.buscarPorId(idSolicitudDeudor)
                .orElseThrow(() -> new IllegalArgumentException("No existe el codeudor."));
        SolicitudCreditoDetalleDTO solicitud = obtenerSolicitud(codeudor.getIdSolicitudCredito());

        service.retirarCodeudor(idSolicitudDeudor);

        String descripcion = "RETIRAR CODEUDOR DE SOLICITUD DE CREDITO: solicitud="
                + solicitud.getNumeroSolicitud()
                + "; cédula titular=" + solicitud.getDocumento()
                + "; nombre titular=" + solicitud.getNombreCompleto()
                + "; cédula codeudor=" + codeudor.getDocumento()
                + "; nombre codeudor=" + codeudor.getNombreCompleto() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CARTERA",
                "RETIRAR CODEUDOR DE SOLICITUD DE CREDITO",
                descripcion,
                httpRequest
        );

        return ResponseEntity.noContent().build();
    }

    private SolicitudCreditoDetalleDTO obtenerSolicitud(Integer idSolicitudCredito) {
        return solicitudCreditoService.buscarPorId(idSolicitudCredito)
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró la solicitud para auditoría."));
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