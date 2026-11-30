package co.assip.erp.cartera.originacion.centralriesgo;

import co.assip.erp.cartera.originacion.centralriesgo.dto.SolicitudCentralRiesgoDTO;
import co.assip.erp.cartera.originacion.centralriesgo.dto.SolicitudCentralRiesgoDetalleDTO;
import co.assip.erp.cartera.originacion.centralriesgo.dto.SolicitudCentralRiesgoGuardarRequestDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import co.assip.erp.cartera.originacion.solicitudes.SolicitudCreditoService;
import co.assip.erp.cartera.originacion.solicitudes.dto.SolicitudCreditoDetalleDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Objects;


@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/originacion/central-riesgo")
public class SolicitudCentralRiesgoController {

    private static final String PERMISO_VIEW =
            "CARTERA_ORIGINACION_VIEW";

    private static final String PERMISO_EDIT =
            "CARTERA_ORIGINACION_EDIT";

    // =========================================================
    // DEPENDENCIAS
    // =========================================================

    private final SolicitudCentralRiesgoService service;
    private final SolicitudCreditoService solicitudCreditoService;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // LISTAR POR SOLICITUD
    // =========================================================

    @GetMapping("/solicitud/{idSolicitudCredito}")
    public ResponseEntity<List<SolicitudCentralRiesgoDTO>> listarPorSolicitud(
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
    // LISTAR POR DEUDOR
    // =========================================================

    @GetMapping("/deudor/{idSolicitudDeudor}")
    public ResponseEntity<List<SolicitudCentralRiesgoDTO>> listarPorDeudor(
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
    // CONSULTAR DETALLE
    // =========================================================

    @GetMapping("/{idSolicitudDeudorCentral}")
    public ResponseEntity<SolicitudCentralRiesgoDetalleDTO> buscarPorId(
            @PathVariable Integer idSolicitudDeudorCentral
    ) {

        validarConsulta();

        return service.buscarPorId(
                        idSolicitudDeudorCentral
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
    // GUARDAR / ACTUALIZAR
    // =========================================================

    @PostMapping("/guardar")
    public ResponseEntity<SolicitudCentralRiesgoDetalleDTO> guardar(
            @RequestBody SolicitudCentralRiesgoGuardarRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarEdicion();

        // La regla vigente permite una sola central por deudor.
        SolicitudCentralRiesgoDetalleDTO anterior = service.listarPorDeudor(
                        request.getIdSolicitudDeudor())
                .stream()
                .findFirst()
                .flatMap(registro -> service.buscarPorId(
                        registro.getIdSolicitudDeudorCentral()))
                .orElse(null);

        SolicitudCentralRiesgoDetalleDTO actual = service.guardar(request);
        String cambios = describirCambios(anterior, actual);
        boolean registroInicial = anterior == null;

        // El guardado exitoso no debe generar un segundo evento HTTP técnico.
        httpRequest.setAttribute("ASSIP_AUDITORIA_FUNCIONAL_CONFIRMADA", Boolean.TRUE);

        if (registroInicial || !cambios.isEmpty()) {
            SolicitudCreditoDetalleDTO solicitud = solicitudCreditoService
                    .buscarPorId(actual.getIdSolicitudCredito())
                    .orElseThrow(() -> new IllegalStateException(
                            "No se encontró la solicitud para auditoría de Central de Riesgo."));

            String accion = registroInicial
                    ? "REGISTRAR CENTRAL DE RIESGO EN SOLICITUD DE CREDITO"
                    : "MODIFICAR CENTRAL DE RIESGO EN SOLICITUD DE CREDITO";

            String descripcion = accion
                    + ": solicitud=" + solicitud.getNumeroSolicitud()
                    + "; cédula titular=" + solicitud.getDocumento()
                    + "; nombre titular=" + solicitud.getNombreCompleto()
                    + "; cédula deudor=" + actual.getDocumento()
                    + "; nombre deudor=" + actual.getNombreCompleto()
                    + "; tipo deudor=" + actual.getTipoDeudor()
                    + "; central=" + actual.getNombreCentral()
                    + "; cambios=" + (registroInicial ? "registro inicial" : cambios) + ".";

            logEventoService.registrarEvento(
                    usuarioSesionService.idUsuario(),
                    "CARTERA", accion, descripcion, httpRequest);
        }

        return ResponseEntity.ok(actual);
    }

    // Comparación de datos funcionales, sin incluir fechas ni IDs de auditoría.
    private static String describirCambios(
            SolicitudCentralRiesgoDetalleDTO anterior,
            SolicitudCentralRiesgoDetalleDTO actual
    ) {
        if (anterior == null || actual == null) {
            return "";
        }
        List<String> cambios = new ArrayList<>();
        agregarCambio(cambios, "idCentralRiesgo", anterior.getIdCentralRiesgo(), actual.getIdCentralRiesgo());
        agregarCambio(cambios, "fechaConsulta", anterior.getFechaConsulta(), actual.getFechaConsulta());
        agregarCambio(cambios, "valorInicialObligaciones", anterior.getValorInicialObligaciones(), actual.getValorInicialObligaciones());
        agregarCambio(cambios, "saldoActualObligaciones", anterior.getSaldoActualObligaciones(), actual.getSaldoActualObligaciones());
        agregarCambio(cambios, "valorCuotasMensuales", anterior.getValorCuotasMensuales(), actual.getValorCuotasMensuales());
        agregarCambio(cambios, "cantidadCalificacionA", anterior.getCantidadCalificacionA(), actual.getCantidadCalificacionA());
        agregarCambio(cambios, "cantidadCalificacionB", anterior.getCantidadCalificacionB(), actual.getCantidadCalificacionB());
        agregarCambio(cambios, "cantidadCalificacionC", anterior.getCantidadCalificacionC(), actual.getCantidadCalificacionC());
        agregarCambio(cambios, "cantidadCalificacionD", anterior.getCantidadCalificacionD(), actual.getCantidadCalificacionD());
        agregarCambio(cambios, "cantidadCalificacionE", anterior.getCantidadCalificacionE(), actual.getCantidadCalificacionE());
        agregarCambio(cambios, "cantidadCalificacionK", anterior.getCantidadCalificacionK(), actual.getCantidadCalificacionK());
        agregarCambio(cambios, "cantidadReestructuraciones", anterior.getCantidadReestructuraciones(), actual.getCantidadReestructuraciones());
        agregarCambio(cambios, "cantidadRefinanciaciones", anterior.getCantidadRefinanciaciones(), actual.getCantidadRefinanciaciones());
        agregarCambio(cambios, "cantidadCuentasEmbargadas", anterior.getCantidadCuentasEmbargadas(), actual.getCantidadCuentasEmbargadas());
        agregarCambio(cambios, "puntajeCentral", anterior.getPuntajeCentral(), actual.getPuntajeCentral());
        agregarCambio(cambios, "calificacionCentral", anterior.getCalificacionCentral(), actual.getCalificacionCentral());
        agregarCambio(cambios, "calificacionCualitativa", anterior.getCalificacionCualitativa(), actual.getCalificacionCualitativa());
        agregarCambio(cambios, "observacion", anterior.getObservacion(), actual.getObservacion());
        return String.join("; ", cambios);
    }

    private static void agregarCambio(
            List<String> cambios, String campo, Object anterior, Object actual
    ) {
        if (!iguales(anterior, actual)) {
            cambios.add(campo + " [" + mostrar(anterior) + " -> " + mostrar(actual) + "]");
        }
    }

    private static boolean iguales(Object primero, Object segundo) {
        if (primero instanceof BigDecimal a && segundo instanceof BigDecimal b) {
            return a.compareTo(b) == 0;
        }
        if (primero instanceof String || segundo instanceof String) {
            return Objects.equals(normalizar(primero), normalizar(segundo));
        }
        return Objects.equals(primero, segundo);
    }

    private static String normalizar(Object valor) {
        return valor == null ? "" : valor.toString().trim();
    }

    private static String mostrar(Object valor) {
        String texto = normalizar(valor);
        return texto.isEmpty() ? "(vacío)" : texto;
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