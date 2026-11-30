package co.assip.erp.cartera.originacion.analisis;

import co.assip.erp.cartera.originacion.analisis.dto.SolicitudAnalisisComponenteDTO;
import co.assip.erp.cartera.originacion.analisis.dto.SolicitudAnalisisDeudorDTO;
import co.assip.erp.cartera.originacion.analisis.dto.SolicitudAnalisisPersistenciaDTO;
import co.assip.erp.cartera.originacion.analisis.dto.SolicitudAnalisisResultadoDTO;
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
@RequestMapping("/cartera/originacion/analisis")
public class SolicitudAnalisisController {

    private static final String PERMISO_VIEW =
            "CARTERA_ORIGINACION_VIEW";

    private static final String PERMISO_ANALISIS =
            "CARTERA_ORIGINACION_ANALISIS";

    // =========================================================
    // DEPENDENCIAS
    // =========================================================

    private static final String ACCION_GUARDAR =
            "GUARDAR ANALISIS DE SOLICITUD DE CREDITO";

    private final SolicitudAnalisisService service;
    private final SolicitudCreditoService solicitudCreditoService;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // RESULTADO ACTUAL DE LA SOLICITUD
    // =========================================================

    @GetMapping("/{idSolicitudCredito}/resultado")
    public ResponseEntity<SolicitudAnalisisResultadoDTO> obtenerResultadoSolicitud(
            @PathVariable Integer idSolicitudCredito
    ) {

        validarConsulta();

        return service.obtenerResultadoSolicitud(
                        idSolicitudCredito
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
    // RESULTADOS POR DEUDOR
    // =========================================================

    @GetMapping("/{idSolicitudCredito}/deudores")
    public ResponseEntity<List<SolicitudAnalisisDeudorDTO>> listarDeudores(
            @PathVariable Integer idSolicitudCredito
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.listarDeudores(
                        idSolicitudCredito
                )
        );
    }

    // =========================================================
    // COMPONENTES
    // =========================================================

    @GetMapping("/{idSolicitudCredito}/componentes")
    public ResponseEntity<List<SolicitudAnalisisComponenteDTO>> listarComponentes(
            @PathVariable Integer idSolicitudCredito
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.listarComponentes(
                        idSolicitudCredito
                )
        );
    }

    // =========================================================
    // GUARDAR ANÁLISIS ACTUAL
    // =========================================================

    @PostMapping("/{idSolicitudCredito}/persistir")
    public ResponseEntity<SolicitudAnalisisPersistenciaDTO> persistirAnalisis(
            @PathVariable Integer idSolicitudCredito,
            HttpServletRequest httpRequest
    ) {

        validarAnalisis();

        // Se mantiene intacta la persistencia vigente: el Repository
        // actualiza el análisis y reconstruye sus componentes.
        SolicitudAnalisisPersistenciaDTO resultado =
                service.persistirAnalisis(idSolicitudCredito);

        SolicitudCreditoDetalleDTO solicitud = solicitudCreditoService
                .buscarPorId(idSolicitudCredito)
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró la solicitud para auditoría de Análisis."));

        List<SolicitudAnalisisDeudorDTO> deudores =
                service.listarDeudores(idSolicitudCredito);

        StringBuilder participantes = new StringBuilder();
        for (SolicitudAnalisisDeudorDTO deudor : deudores) {
            if (participantes.length() > 0) {
                participantes.append(" | ");
            }
            participantes.append(deudor.getTipoDeudor())
                    .append(": cédula=").append(deudor.getDocumento())
                    .append(", nombre=").append(deudor.getNombreCompleto())
                    .append(", puntaje=").append(deudor.getPuntajeTotal())
                    .append(", perfil=").append(deudor.getPerfilRiesgo())
                    .append(", recomendación=").append(deudor.getRecomendacion());
        }

        String descripcion = ACCION_GUARDAR
                + ": solicitud=" + solicitud.getNumeroSolicitud()
                + "; cédula titular=" + solicitud.getDocumento()
                + "; nombre titular=" + solicitud.getNombreCompleto()
                + "; análisis guardados=" + resultado.getAnalisisGuardados()
                + "; componentes guardados=" + resultado.getDetallesGuardados()
                + "; estado=" + resultado.getEstadoAnalisis()
                + "; recomendación=" + resultado.getRecomendacion()
                + "; participantes=" + participantes + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CARTERA",
                ACCION_GUARDAR,
                descripcion,
                httpRequest
        );

        // Evita duplicar el registro técnico HTTP en una operación exitosa.
        httpRequest.setAttribute(
                "ASSIP_AUDITORIA_FUNCIONAL_CONFIRMADA",
                Boolean.TRUE
        );

        return ResponseEntity.ok(resultado);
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

    private void validarAnalisis() {

        accessValidator.validarAcceso(
                usuarioActual(),
                PERMISO_ANALISIS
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