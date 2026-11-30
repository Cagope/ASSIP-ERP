
package co.assip.erp.contabilidad.comprobantes.editar;

import co.assip.erp.general.agencia.AgenciaRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Expone la modificación de comprobantes manuales existentes. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/comprobantes")
public class ComprobantesEditarController {

    private final ComprobantesEditarService service;
    private final AgenciaRepository agenciaRepository;
    private final UsuarioSesionService usuarioSesionService;
    private final LogEventoService logEventoService;
    private final NamedParameterJdbcTemplate jdbc;

    /**
     * Actualiza un comprobante manual sin cambiar su agencia, tipo, número ni fecha.
     * El servicio valida permisos, período abierto, movimientos. El controlador registra la auditoría.
     */
    @Transactional
    @PutMapping("/{idAgencia}/{tipoComprobante}/{numeroComprobante}")
    public ResponseEntity<ComprobanteEditadoResponse> editar(
            @PathVariable Integer idAgencia,
            @PathVariable String tipoComprobante,
            @PathVariable String numeroComprobante,
            @RequestBody ComprobantesEditarService.SolicitudEdicion solicitud,
            HttpServletRequest request
    ) {
        LocalDate fecha = service.editar(idAgencia, tipoComprobante, numeroComprobante, solicitud, request);
        registrarAuditoria(idAgencia, tipoComprobante.trim().toUpperCase(),
                numeroComprobante.trim(), fecha, solicitud, request);

        return ResponseEntity.ok(new ComprobanteEditadoResponse(
                idAgencia,
                tipoComprobante.trim().toUpperCase(),
                numeroComprobante.trim(),
                "Comprobante actualizado correctamente."
        ));
    }

    /** Registra una sola auditoría funcional después de actualizar el comprobante. */
    private void registrarAuditoria(Integer idAgencia, String tipo, String numero,
                                    LocalDate fecha, ComprobantesEditarService.SolicitudEdicion solicitud,
                                    HttpServletRequest request) {
        String agencia = agenciaRepository.findById(idAgencia)
                .map(a -> a.getCodigoAgencia() + " - " + a.getNombreAgencia())
                .orElse("NO IDENTIFICADA");
        List<String> nombres = jdbc.query("""
                SELECT nombre_tipo_comprobante
                FROM contabilidad.tipos_comprobantes
                WHERE tipo_comprobante = :tipo AND id_agencia = :agencia
                """, Map.of("tipo", tipo, "agencia", idAgencia),
                (rs, rowNum) -> rs.getString("nombre_tipo_comprobante"));
        String tipoDescripcion = nombres.isEmpty() || nombres.get(0) == null
                ? tipo : tipo + " - " + nombres.get(0);
        BigDecimal debitos = solicitud.movimientos().stream()
                .map(ComprobantesEditarService.MovimientoEdicion::valorDebito)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal creditos = solicitud.movimientos().stream()
                .map(ComprobantesEditarService.MovimientoEdicion::valorCredito)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),
                "CONTABILIDAD", "EDITAR COMPROBANTE",
                "Agencia=" + agencia
                        + " | Tipo=" + tipoDescripcion
                        + " | Numero=" + numero
                        + " | Fecha contable=" + fecha
                        + " | Concepto=" + solicitud.conceptoComprobante().trim()
                        + " | Debitos=" + debitos.toPlainString()
                        + " | Creditos=" + creditos.toPlainString()
                        + " | Movimientos=" + solicitud.movimientos().size()
                        + " | Origen=MANUAL", request);
    }

    /** Identifica el comprobante actualizado y confirma la operación. */
    public record ComprobanteEditadoResponse(
            Integer idAgencia,
            String tipoComprobante,
            String numeroComprobante,
            String mensaje
    ) {}
}
