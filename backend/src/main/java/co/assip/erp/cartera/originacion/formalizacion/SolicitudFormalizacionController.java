package co.assip.erp.cartera.originacion.formalizacion;

import co.assip.erp.cartera.originacion.formalizacion.dto.SolicitudFormalizacionBandejaDTO;
import co.assip.erp.cartera.originacion.formalizacion.dto.SolicitudFormalizacionDetalleDTO;
import co.assip.erp.cartera.originacion.formalizacion.dto.SolicitudFormalizacionGuardarRequestDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;
import java.util.ArrayList;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/originacion/formalizacion")
public class SolicitudFormalizacionController {

    private static final String PERMISO_VIEW =
            "CARTERA_ORIGINACION_VIEW";

    private static final String PERMISO_EDIT =
            "CARTERA_ORIGINACION_EDIT";

    // =========================================================
    // DEPENDENCIAS
    // =========================================================

    private final LogEventoService logEventoService;
    private final SolicitudFormalizacionService service;
    private final SolicitudFormalizacionValidacionService validacionService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // BANDEJA DE FORMALIZACIÓN
    // =========================================================

    @GetMapping("/bandeja")
    public ResponseEntity<List<SolicitudFormalizacionBandejaDTO>> listarBandeja() {

        validarConsulta();

        List<SolicitudFormalizacionBandejaDTO> resultado =
                service.listarBandeja();

        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // CONSULTAR SOLICITUD PARA FORMALIZACIÓN
    // =========================================================

    @GetMapping("/{idSolicitudCredito}")
    public ResponseEntity<SolicitudFormalizacionDetalleDTO> consultar(
            @PathVariable Integer idSolicitudCredito
    ) {

        validarConsulta();

        SolicitudFormalizacionDetalleDTO resultado =
                service.consultar(idSolicitudCredito);

        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // SIMULAR CONDICIONES FINANCIERAS
    //
    // Calcula TEA y cuota con las condiciones digitadas.
    //
    // No guarda condiciones.
    // No actualiza validaciones de mora ni aportes.
    // No genera pagaré.
    // No cambia de proceso.
    // =========================================================

    @PostMapping("/{idSolicitudCredito}/simular")
    public ResponseEntity<
            SolicitudFormalizacionService.ResultadoSimulacionFinanciera
            > simular(
            @PathVariable Integer idSolicitudCredito,
            @Valid
            @RequestBody SolicitudFormalizacionGuardarRequestDTO request
    ) {

        validarEdicion();

        SolicitudFormalizacionService.ResultadoSimulacionFinanciera resultado =
                service.simular(
                        idSolicitudCredito,
                        request
                );

        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // VALIDAR CONDICIONES DE FORMALIZACIÓN
    //
    // Estado de solicitud, personas vinculadas, mora,
    // aportes, reciprocidad, simultaneidad y tasa máxima.
    //
    // No guarda las condiciones financieras.
    // No genera pagaré.
    // No cambia de proceso.
    // =========================================================

    @PostMapping("/{idSolicitudCredito}/validar")
    public ResponseEntity<
            SolicitudFormalizacionValidacionService.ResultadoValidacionFormalizacion
            > validar(
            @PathVariable Integer idSolicitudCredito,
            @Valid
            @RequestBody SolicitudFormalizacionGuardarRequestDTO request
    ) {

        validarEdicion();

        // Impide validar solicitudes de agencias ajenas mediante la API.
        service.consultar(idSolicitudCredito);

        SolicitudFormalizacionValidacionService.ResultadoValidacionFormalizacion resultado =
                validacionService.validar(
                        idSolicitudCredito,
                        request
                );

        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // GUARDAR CONDICIONES DEFINITIVAS
    //
    // Calcula TEA y cuota.
    // Guarda las condiciones y el concepto de formalización.
    //
    // No genera pagaré.
    // No constituye crédito.
    // No cambia de proceso.
    // =========================================================

    @Transactional
    @PutMapping("/{idSolicitudCredito}")
    public ResponseEntity<SolicitudFormalizacionDetalleDTO> guardar(
            @PathVariable Integer idSolicitudCredito,
            @Valid
            @RequestBody SolicitudFormalizacionGuardarRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarEdicion();
        SolicitudFormalizacionDetalleDTO anterior = service.consultar(idSolicitudCredito);

        SolicitudFormalizacionDetalleDTO resultado =
                service.guardar(
                        idSolicitudCredito,
                        request
                );

        List<String> cambios = cambiosCondiciones(anterior, resultado);
        if (!cambios.isEmpty()) {
            registrarAuditoria("GUARDAR CONDICIONES DEFINITIVAS DE FORMALIZACION",
                    identificacion(resultado) + "; cambios=" + String.join("; ", cambios), httpRequest);
        }
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // CONSULTAR PROPUESTA DEL PAGARÉ
    //
    // Presenta consecutivo provisional del parámetro 605.
    // Sugiere fecha actual y muestra datos de la solicitud.
    //
    // No reserva consecutivo.
    // No constituye crédito.
    // =========================================================

    @GetMapping("/{idSolicitudCredito}/propuesta-pagare")
    public ResponseEntity<
            SolicitudFormalizacionService.PropuestaPagare
            > consultarPropuestaPagare(
            @PathVariable Integer idSolicitudCredito
    ) {

        validarConsulta();

        SolicitudFormalizacionService.PropuestaPagare resultado =
                service.consultarPropuestaPagare(idSolicitudCredito);

        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // GENERAR PAGARÉ
    //
    // Revalida condiciones definitivas.
    // Obtiene consecutivo definitivo 605 por agencia.
    // Registra la fecha elegida en fecha_inclusion_sistema.
    // Constituye crédito pendiente de desembolso.
    //
    // No desembolsa ni cambia de proceso.
    // =========================================================

    @Transactional
    @PostMapping("/{idSolicitudCredito}/generar-pagare")
    public ResponseEntity<SolicitudFormalizacionDetalleDTO> generarPagare(
            @PathVariable Integer idSolicitudCredito,
            @Valid @RequestBody GenerarPagareRequest request,
            HttpServletRequest httpRequest
    ) {

        validarEdicion();

        SolicitudFormalizacionDetalleDTO resultado =
                service.generarPagare(
                        idSolicitudCredito,
                        request.fechaPagare()
                );

        registrarAuditoria("GENERAR PAGARE DE SOLICITUD DE CREDITO",
                identificacion(resultado)
                        + "; pagaré=" + valor(resultado.getPagareCartera())
                        + "; fecha pagaré=" + request.fechaPagare()
                        + "; estado crédito=" + valor(resultado.getCodigoEstadoCartera()), httpRequest);
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // FINALIZAR FORMALIZACIÓN
    //
    // Proceso 4 - FORMALIZACIÓN
    //         ↓
    // Proceso 5 - DESEMBOLSO
    // =========================================================

    @Transactional
    @PostMapping("/{idSolicitudCredito}/finalizar")
    public ResponseEntity<SolicitudFormalizacionDetalleDTO> finalizar(
            @PathVariable Integer idSolicitudCredito,
            HttpServletRequest httpRequest
    ) {

        validarEdicion();

        SolicitudFormalizacionDetalleDTO resultado =
                service.finalizar(idSolicitudCredito);

        registrarAuditoria("FINALIZAR FORMALIZACION DE SOLICITUD DE CREDITO",
                identificacion(resultado)
                        + "; pagaré=" + valor(resultado.getPagareCartera())
                        + "; proceso destino=" + valor(resultado.getNombreProceso())
                        + "; fecha fin formalización=" + resultado.getFechaFinFormalizacion(), httpRequest);
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // AUDITORÍA FUNCIONAL: SOLO OPERACIONES CONFIRMADAS
    // =========================================================

    private void registrarAuditoria(String accion, String detalle, HttpServletRequest request) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CARTERA",
                accion, accion + ": " + detalle + ".", request);
    }

    private String identificacion(SolicitudFormalizacionDetalleDTO d) {
        return "solicitud=" + valor(d.getNumeroSolicitud())
                + "; cédula titular=" + valor(d.getDocumento())
                + "; nombre titular=" + valor(d.getNombreCompleto());
    }

    private String valor(Object dato) {
        return dato == null || dato.toString().isBlank() ? "(no registrado)" : dato.toString().trim();
    }

    private void cambio(List<String> cambios, String nombre, Object antes, Object despues) {
        if (!Objects.equals(antes, despues)) {
            cambios.add(nombre + " [" + valor(antes) + " -> " + valor(despues) + "]");
        }
    }

    private List<String> cambiosCondiciones(SolicitudFormalizacionDetalleDTO a,
                                             SolicitudFormalizacionDetalleDTO d) {
        List<String> cambios = new ArrayList<>();
        cambio(cambios, "valor formalizado", a.getValorFormalizado(), d.getValorFormalizado());
        cambio(cambios, "plazo formalizado", a.getPlazoFormalizado(), d.getPlazoFormalizado());
        cambio(cambios, "forma pago", a.getCodigoFormaPagoFormalizada(), d.getCodigoFormaPagoFormalizada());
        cambio(cambios, "periodo interés", a.getPeriodoCodigoInteresFormalizado(), d.getPeriodoCodigoInteresFormalizado());
        cambio(cambios, "modalidad interés", a.getTipoModalidadInteresFormalizado(), d.getTipoModalidadInteresFormalizado());
        cambio(cambios, "amortización capital", a.getAmortizacionCapitalFormalizada(), d.getAmortizacionCapitalFormalizada());
        cambio(cambios, "tipo cuota", a.getCodigoTipoCuotaFormalizada(), d.getCodigoTipoCuotaFormalizada());
        cambio(cambios, "gracia capital", a.getMesesGraciaCapitalFormalizados(), d.getMesesGraciaCapitalFormalizados());
        cambio(cambios, "gracia interés", a.getMesesGraciaInteresFormalizados(), d.getMesesGraciaInteresFormalizados());
        cambio(cambios, "tasa nominal", a.getTasaNominalFormalizada(), d.getTasaNominalFormalizada());
        cambio(cambios, "tasa efectiva anual", a.getTasaEfectivaAnualFormalizada(), d.getTasaEfectivaAnualFormalizada());
        cambio(cambios, "cuota", a.getValorCuotaFormalizada(), d.getValorCuotaFormalizada());
        cambio(cambios, "concepto", a.getConceptoFormalizacion(), d.getConceptoFormalizacion());
        return cambios;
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
    // REQUEST PARA GRABAR PAGARÉ
    // =========================================================

    public record GenerarPagareRequest(
            @NotNull LocalDate fechaPagare
    ) {
    }
}