package co.assip.erp.contabilidad.comprobantes.copiar;

import co.assip.erp.contabilidad.comprobantes.copiar.dto.ComprobanteCopiarRequestDTO;
import co.assip.erp.contabilidad.comprobantes.consulta.ComprobantesConsultaRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Objects;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Expone exclusivamente la copia de comprobantes contables. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/comprobantes/copiar")
public class ComprobantesCopiarController {
    private final ComprobantesCopiarService service;
    private final ComprobantesConsultaRepository consultaRepository;
    private final UsuarioSesionService usuarioSesionService;
    private final LogEventoService logEventoService;

    /** Copia el origen a un nuevo comprobante manual validado en destino. */
    @Transactional
    @PostMapping
    public ResponseEntity<ComprobanteCopiadoResponse> copiar(
            @RequestBody ComprobanteCopiarRequestDTO solicitud,
            HttpServletRequest request
    ) {
        String numero = service.copiar(solicitud, request);
        registrarAuditoria(solicitud, numero, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new ComprobanteCopiadoResponse(
                        solicitud.idAgenciaDestino(),
                        solicitud.tipoComprobanteDestino().trim().toUpperCase(),
                        numero,
                        "Comprobante copiado correctamente."
                )
        );
    }

    /** Registra una sola auditoría de la copia efectivamente realizada. */
    private void registrarAuditoria(ComprobanteCopiarRequestDTO solicitud, String numero,
                                    HttpServletRequest request) {
        var origen = consultaRepository.consultarCabecera(
                solicitud.idAgenciaOrigen(), solicitud.tipoComprobanteOrigen(),
                solicitud.numeroComprobanteOrigen()).orElseThrow();
        var destino = consultaRepository.consultarCabecera(
                solicitud.idAgenciaDestino(), solicitud.tipoComprobanteDestino().trim().toUpperCase(),
                numero).orElseThrow();
        var movimientos = consultaRepository.consultarMovimientos(
                destino.idAgencia(), destino.tipoComprobante(), destino.numeroComprobante());
        BigDecimal debitos = movimientos.stream()
                .map(ComprobantesConsultaRepository.MovimientoComprobante::valorDebito)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal creditos = movimientos.stream()
                .map(ComprobantesConsultaRepository.MovimientoComprobante::valorCredito)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),
                "CONTABILIDAD", "COPIAR COMPROBANTE",
                "Agencia origen=" + agencia(origen)
                        + " | Tipo origen=" + tipo(origen)
                        + " | Numero origen=" + origen.numeroComprobante()
                        + " | Agencia destino=" + agencia(destino)
                        + " | Tipo destino=" + tipo(destino)
                        + " | Numero destino=" + destino.numeroComprobante()
                        + " | Fecha contable=" + destino.fechaContable()
                        + " | Concepto=" + destino.conceptoComprobante()
                        + " | Debitos=" + debitos.toPlainString()
                        + " | Creditos=" + creditos.toPlainString()
                        + " | Movimientos=" + movimientos.size()
                        + " | Origen=MANUAL", request);
    }

    private String agencia(ComprobantesConsultaRepository.CabeceraComprobante c) {
        return c.codigoAgencia() + " - " + c.nombreAgencia();
    }

    private String tipo(ComprobantesConsultaRepository.CabeceraComprobante c) {
        return c.nombreTipoComprobante() == null ? c.tipoComprobante()
                : c.tipoComprobante() + " - " + c.nombreTipoComprobante();
    }

    /** Identificación definitiva del comprobante creado por copia. */
    public record ComprobanteCopiadoResponse(
            Integer idAgencia,
            String tipoComprobante,
            String numeroComprobante,
            String mensaje
    ) {}
}
