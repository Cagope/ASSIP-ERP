package co.assip.erp.cartera.referencias;

import co.assip.erp.cartera.referencias.dto.SolicitudReferenciaListadoDTO;
import co.assip.erp.cartera.referencias.dto.SolicitudReferenciaParticipanteDTO;
import co.assip.erp.cartera.referencias.dto.SolicitudReferenciaPersonalDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/referencias-personales")
public class SolicitudReferenciaController {

    private static final String PERMISO_VIEW =
            "CARTERA_ORIGINACION_VIEW";

    private static final String PERMISO_EDIT =
            "CARTERA_ORIGINACION_EDIT";

    // =========================================================
    // DEPENDENCIAS
    // =========================================================

    private final SolicitudReferenciaService service;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // 1. LISTAR SOLICITUDES
    // =========================================================

    @GetMapping
    public List<SolicitudReferenciaListadoDTO> listar(
            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            String numeroSolicitud,

            @RequestParam(required = false)
            String documento,

            @RequestParam(required = false)
            String nombreSolicitante,

            @RequestParam(required = false)
            Integer idAsesor,

            @RequestParam(required = false)
            Integer idSolicitudProceso,

            @RequestParam(required = false)
            String estadoReferencias
    ) {

        validarConsulta();

        return service.listar(
                idAgencia,
                numeroSolicitud,
                documento,
                nombreSolicitante,
                idAsesor,
                idSolicitudProceso,
                estadoReferencias
        );
    }

    // =========================================================
    // 2. CONSULTAR SOLICITUD
    // =========================================================

    @GetMapping("/{idSolicitudCredito}")
    public SolicitudReferenciaListadoDTO buscarPorSolicitud(
            @PathVariable
            Integer idSolicitudCredito
    ) {

        validarConsulta();

        return service.buscarPorSolicitud(
                idSolicitudCredito
        );
    }

    // =========================================================
    // 3. LISTAR PARTICIPANTES
    // =========================================================

    @GetMapping("/{idSolicitudCredito}/participantes")
    public List<SolicitudReferenciaParticipanteDTO>
    listarParticipantes(
            @PathVariable
            Integer idSolicitudCredito
    ) {

        validarConsulta();

        return service.listarParticipantes(
                idSolicitudCredito
        );
    }

    // =========================================================
    // 4. CONSULTAR PARTICIPANTE
    // =========================================================

    @GetMapping(
            "/{idSolicitudCredito}/participantes/{idSolicitudDeudor}"
    )
    public SolicitudReferenciaParticipanteDTO buscarParticipante(
            @PathVariable
            Integer idSolicitudCredito,

            @PathVariable
            Integer idSolicitudDeudor
    ) {

        validarConsulta();

        return service.buscarParticipante(
                idSolicitudCredito,
                idSolicitudDeudor
        );
    }

    // =========================================================
    // 5. LISTAR REFERENCIAS DE UNA SOLICITUD
    // =========================================================

    @GetMapping("/{idSolicitudCredito}/referencias")
    public List<SolicitudReferenciaPersonalDTO>
    listarReferenciasPorSolicitud(
            @PathVariable
            Integer idSolicitudCredito
    ) {

        validarConsulta();

        return service.listarReferenciasPorSolicitud(
                idSolicitudCredito
        );
    }

    // =========================================================
    // 6. LISTAR REFERENCIAS DE UN PARTICIPANTE
    // =========================================================

    @GetMapping(
            "/{idSolicitudCredito}/participantes/{idSolicitudDeudor}/referencias"
    )
    public List<SolicitudReferenciaPersonalDTO>
    listarReferenciasPorParticipante(
            @PathVariable
            Integer idSolicitudCredito,

            @PathVariable
            Integer idSolicitudDeudor
    ) {

        validarConsulta();

        return service.listarReferenciasPorParticipante(
                idSolicitudCredito,
                idSolicitudDeudor
        );
    }

    // =========================================================
    // 7. CONSULTAR UNA REFERENCIA PERSONAL
    // =========================================================

    @GetMapping("/referencias/{idSolicitudReferenciaPersonal}")
    public SolicitudReferenciaPersonalDTO buscarReferenciaPorId(
            @PathVariable
            Long idSolicitudReferenciaPersonal
    ) {

        validarConsulta();

        return service.buscarReferenciaPorId(
                idSolicitudReferenciaPersonal
        );
    }

    // =========================================================
    // 8. INICIAR GESTIÓN DE REFERENCIAS
    // =========================================================

    @PostMapping("/{idSolicitudCredito}/iniciar")
    public Long iniciarGestion(
            @PathVariable
            Integer idSolicitudCredito
    ) {

        validarEdicion();

        return service.iniciarGestion(
                idSolicitudCredito
        );
    }

    // =========================================================
    // 9. REGISTRAR REFERENCIA PERSONAL
    // =========================================================

    @PostMapping(
            "/{idSolicitudCredito}/participantes/{idSolicitudDeudor}/referencias"
    )
    @ResponseStatus(HttpStatus.CREATED)
    public SolicitudReferenciaPersonalDTO crearReferencia(
            @PathVariable
            Integer idSolicitudCredito,

            @PathVariable
            Integer idSolicitudDeudor,

            @RequestBody
            SolicitudReferenciaPersonalDTO dto,

            HttpServletRequest httpRequest
    ) {

        validarEdicion();

        dto.setIdSolicitudCredito(
                idSolicitudCredito
        );

        dto.setIdSolicitudDeudor(
                idSolicitudDeudor
        );

        SolicitudReferenciaPersonalDTO creada = service.crearReferencia(dto);

        SolicitudReferenciaListadoDTO solicitud = service.buscarPorSolicitud(idSolicitudCredito);
        SolicitudReferenciaParticipanteDTO participante =
                service.buscarParticipante(idSolicitudCredito, idSolicitudDeudor);

        String descripcion = "REGISTRAR REFERENCIA PERSONAL DE SOLICITUD DE CREDITO"
                + ": solicitud=" + valor(solicitud.getNumeroSolicitud())
                + "; cédula titular=" + valor(solicitud.getDocumento())
                + "; nombre titular=" + valor(solicitud.getNombreSolicitante())
                + "; tipo participante=" + valor(participante.getTipoDeudor())
                + "; cédula participante=" + valor(participante.getDocumento())
                + "; nombre participante=" + valor(participante.getNombreCompleto())
                + "; referencia=" + valor(creada.getNombreCompleto())
                + "; celular=" + valor(creada.getTelefonoCelular())
                + "; fijo=" + valor(creada.getTelefonoFijo()) + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CARTERA",
                "REGISTRAR REFERENCIA PERSONAL DE SOLICITUD DE CREDITO",
                descripcion,
                httpRequest
        );

        return creada;
    }

    // =========================================================
    // 10. ACTUALIZAR DATOS DE CONTACTO
    // =========================================================

    @PutMapping("/referencias/{idSolicitudReferenciaPersonal}")
    public SolicitudReferenciaPersonalDTO actualizarReferencia(
            @PathVariable Long idSolicitudReferenciaPersonal,
            @RequestBody SolicitudReferenciaPersonalDTO dto,
            HttpServletRequest httpRequest
    ) {
        validarEdicion();
        SolicitudReferenciaPersonalDTO anterior = service.buscarReferenciaPorId(idSolicitudReferenciaPersonal);
        SolicitudReferenciaPersonalDTO actualizada = service.actualizarReferencia(idSolicitudReferenciaPersonal, dto);

        String cambios = unirCambios(
                cambio("nombre", anterior.getNombreCompleto(), actualizada.getNombreCompleto()),
                cambio("celular", anterior.getTelefonoCelular(), actualizada.getTelefonoCelular()),
                cambio("fijo", anterior.getTelefonoFijo(), actualizada.getTelefonoFijo())
        );
        if (!cambios.isBlank()) {
            auditarReferencia("MODIFICAR REFERENCIA PERSONAL DE SOLICITUD DE CREDITO",
                    actualizada, "; cambios=" + cambios, httpRequest);
        }
        return actualizada;
    }

    // =========================================================
    // 11. REGISTRAR O MODIFICAR ENTREVISTA
    // =========================================================

    @PutMapping("/referencias/{idSolicitudReferenciaPersonal}/entrevista")
    public SolicitudReferenciaPersonalDTO registrarEntrevista(
            @PathVariable Long idSolicitudReferenciaPersonal,
            @RequestBody EntrevistaReferenciaRequest request,
            HttpServletRequest httpRequest
    ) {
        validarEdicion();
        SolicitudReferenciaPersonalDTO anterior = service.buscarReferenciaPorId(idSolicitudReferenciaPersonal);
        SolicitudReferenciaPersonalDTO actualizada = service.registrarEntrevista(
                idSolicitudReferenciaPersonal,
                request.medioEntrevista(),
                request.contactoEstablecido(),
                request.conceptoReferencia()
        );
        String cambios = unirCambios(
                cambio("medio", anterior.getMedioEntrevista(), actualizada.getMedioEntrevista()),
                cambio("contacto establecido", anterior.getContactoEstablecido(), actualizada.getContactoEstablecido()),
                cambio("concepto", anterior.getConceptoReferencia(), actualizada.getConceptoReferencia())
        );
        boolean inicial = anterior.getFechaHoraLlamada() == null;
        if (inicial || !cambios.isBlank()) {
            String accion = inicial
                    ? "REGISTRAR ENTREVISTA DE REFERENCIA DE SOLICITUD DE CREDITO"
                    : "MODIFICAR ENTREVISTA DE REFERENCIA DE SOLICITUD DE CREDITO";
            auditarReferencia(accion, actualizada,
                    "; medio=" + valor(actualizada.getMedioEntrevista())
                            + "; contacto establecido=" + valorObjeto(actualizada.getContactoEstablecido())
                            + (inicial ? "; concepto=" + valor(actualizada.getConceptoReferencia())
                            : "; cambios=" + cambios), httpRequest);
        }
        return actualizada;
    }

    // =========================================================
    // 12. DESACTIVAR REFERENCIA PERSONAL
    // =========================================================

    @DeleteMapping("/referencias/{idSolicitudReferenciaPersonal}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivarReferencia(
            @PathVariable Long idSolicitudReferenciaPersonal,
            HttpServletRequest httpRequest
    ) {
        validarEdicion();
        SolicitudReferenciaPersonalDTO anterior = service.buscarReferenciaPorId(idSolicitudReferenciaPersonal);
        service.desactivarReferencia(idSolicitudReferenciaPersonal);
        auditarReferencia("DESACTIVAR REFERENCIA PERSONAL DE SOLICITUD DE CREDITO",
                anterior, "", httpRequest);
    }

    // =========================================================
    // 13. CERRAR GESTIÓN DE REFERENCIAS
    // =========================================================

    @PostMapping("/{idSolicitudCredito}/cerrar")
    public SolicitudReferenciaListadoDTO cerrarGestion(
            @PathVariable Integer idSolicitudCredito,
            @RequestBody CierreReferenciaRequest request,
            HttpServletRequest httpRequest
    ) {
        validarEdicion();
        SolicitudReferenciaListadoDTO cerrada = service.cerrarGestion(
                idSolicitudCredito, request.tipoCierre(), request.observacionCierre());
        String accion = "CERRAR GESTION DE REFERENCIAS DE SOLICITUD DE CREDITO";
        String descripcion = accion
                + ": solicitud=" + valor(cerrada.getNumeroSolicitud())
                + "; cédula titular=" + valor(cerrada.getDocumento())
                + "; nombre titular=" + valor(cerrada.getNombreSolicitante())
                + "; tipo cierre=" + valor(cerrada.getTipoCierre())
                + "; observación=" + valor(cerrada.getObservacionCierre()) + ".";
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),
                "CARTERA", accion, descripcion, httpRequest);
        return cerrada;
    }

    // =========================================================
    // AUDITORÍA FUNCIONAL
    // =========================================================

    private void auditarReferencia(String accion, SolicitudReferenciaPersonalDTO referencia,
                                   String detalle, HttpServletRequest httpRequest) {
        SolicitudReferenciaListadoDTO solicitud = service.buscarPorSolicitud(referencia.getIdSolicitudCredito());
        SolicitudReferenciaParticipanteDTO participante = service.buscarParticipante(
                referencia.getIdSolicitudCredito(), referencia.getIdSolicitudDeudor());
        String descripcion = accion
                + ": solicitud=" + valor(solicitud.getNumeroSolicitud())
                + "; cédula titular=" + valor(solicitud.getDocumento())
                + "; nombre titular=" + valor(solicitud.getNombreSolicitante())
                + "; tipo participante=" + valor(participante.getTipoDeudor())
                + "; cédula participante=" + valor(participante.getDocumento())
                + "; nombre participante=" + valor(participante.getNombreCompleto())
                + "; referencia=" + valor(referencia.getNombreCompleto())
                + "; celular=" + valor(referencia.getTelefonoCelular())
                + "; fijo=" + valor(referencia.getTelefonoFijo())
                + detalle + ".";
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),
                "CARTERA", accion, descripcion, httpRequest);
    }

    private static String cambio(String campo, Object anterior, Object nuevo) {
        String a = valorObjeto(anterior);
        String n = valorObjeto(nuevo);
        return Objects.equals(a, n) ? "" : campo + " [" + a + " -> " + n + "]";
    }

    private static String valorObjeto(Object dato) {
        return dato == null || dato.toString().isBlank() ? "(sin registrar)" : dato.toString().trim();
    }

    private static String unirCambios(String... cambios) {
        return java.util.Arrays.stream(cambios).filter(c -> !c.isBlank())
                .collect(java.util.stream.Collectors.joining("; "));
    }

    private static String valor(String dato) {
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

    private Usuario usuarioActual() {

        Usuario usuarioActual = new Usuario();

        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        return usuarioActual;
    }

    // =========================================================
    // REQUEST - ENTREVISTA
    // =========================================================

    public record EntrevistaReferenciaRequest(
            String medioEntrevista,
            Boolean contactoEstablecido,
            String conceptoReferencia
    ) {
    }

    // =========================================================
    // REQUEST - CIERRE
    // =========================================================

    public record CierreReferenciaRequest(
            String tipoCierre,
            String observacionCierre
    ) {
    }
}