package co.assip.erp.cartera.originacion.bienes;

import co.assip.erp.cartera.originacion.bienes.dto.SolicitudBienCreditoRespaldadoDTO;
import co.assip.erp.cartera.originacion.bienes.dto.SolicitudBienDTO;
import co.assip.erp.cartera.originacion.bienes.dto.SolicitudBienSeleccionRequestDTO;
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
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/originacion/bienes")
public class SolicitudBienController {

    private static final String PERMISO_VIEW =
            "CARTERA_ORIGINACION_VIEW";

    private static final String PERMISO_EDIT =
            "CARTERA_ORIGINACION_EDIT";

    // =========================================================
    // DEPENDENCIAS
    // =========================================================

    private final SolicitudBienService service;
    private final SolicitudCreditoService solicitudCreditoService;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // LISTAR BIENES DE LA SOLICITUD
    // =========================================================

    @GetMapping("/solicitud/{idSolicitudCredito}")
    public ResponseEntity<List<SolicitudBienDTO>> listarPorSolicitud(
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
    // LISTAR BIENES DE UN DEUDOR
    // =========================================================

    @GetMapping("/deudor/{idSolicitudDeudor}")
    public ResponseEntity<List<SolicitudBienDTO>> listarPorDeudor(
            @PathVariable Integer idSolicitudDeudor
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.listarPorDeudor(
                        idSolicitudDeudor
                )
        );
    }

    // =========================================================
    // CRÉDITOS ACTUALES RESPALDADOS POR UN BIEN
    // =========================================================

    @GetMapping("/{idBien}/creditos-respaldados")
    public ResponseEntity<List<SolicitudBienCreditoRespaldadoDTO>>
    listarCreditosRespaldados(
            @PathVariable Long idBien
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.listarCreditosRespaldados(
                        idBien
                )
        );
    }

    // =========================================================
    // SELECCIONAR / RETIRAR BIEN
    // =========================================================

    @PutMapping("/seleccion")
    public ResponseEntity<SolicitudBienDTO> seleccionar(
            @RequestBody SolicitudBienSeleccionRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarEdicion();

        SolicitudBienService.ResultadoSeleccion resultado =
                service.seleccionarConResultado(request);
        SolicitudBienDTO bien = resultado.bien();

        if (resultado.accion() == SolicitudBienService.AccionBien.SIN_CAMBIOS) {
            return ResponseEntity.ok(bien);
        }
        SolicitudCreditoDetalleDTO solicitud = solicitudCreditoService
                .buscarPorId(bien.getIdSolicitudCredito())
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró la solicitud para auditoría."));

        String accion = switch (resultado.accion()) {
            case SELECCIONAR -> "SELECCIONAR BIEN EN SOLICITUD DE CREDITO";
            case RETIRAR -> "RETIRAR BIEN DE SOLICITUD DE CREDITO";
            case MODIFICAR_OBSERVACION -> "MODIFICAR OBSERVACION DE BIEN EN SOLICITUD DE CREDITO";
            case SIN_CAMBIOS -> throw new IllegalStateException("Operación sin cambios.");
        };

        String descripcion = accion
                + ": solicitud=" + solicitud.getNumeroSolicitud()
                + "; cédula titular=" + solicitud.getDocumento()
                + "; nombre titular=" + solicitud.getNombreCompleto()
                + "; cédula propietario=" + bien.getDocumento()
                + "; nombre propietario=" + bien.getNombreCompleto()
                + "; tipo bien=" + bien.getNombreTipoBien()
                + "; descripción bien=" + bien.getDescripcionGeneral()
                + (resultado.accion() == SolicitudBienService.AccionBien.MODIFICAR_OBSERVACION
                    ? "; observación anterior=" + textoAuditoria(resultado.observacionAnterior())
                      + "; observación nueva=" + textoAuditoria(bien.getObservacion())
                    : "") + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CARTERA",
                accion,
                descripcion,
                httpRequest
        );

        return ResponseEntity.ok(bien);
    }

    // =========================================================
    // =========================================================
    // VALIDAR PASO BIENES
    // =========================================================
    //
    // Para garantía REAL exige al menos un bien seleccionado
    // entre los deudores activos.
    //
    // Para garantía PERSONAL permite continuar sin bienes.
    //
    // =========================================================

    @GetMapping("/solicitud/{idSolicitudCredito}/validar")
    public ResponseEntity<Map<String, Boolean>> validarParaContinuar(
            @PathVariable Integer idSolicitudCredito
    ) {

        validarConsulta();

        service.validarParaContinuar(
                idSolicitudCredito
        );

        return ResponseEntity.ok(
                Map.of(
                        "puedeContinuar",
                        true
                )
        );
    }

    private String textoAuditoria(String valor) {
        return valor == null || valor.isBlank() ? "(sin observación)" : valor.trim();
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