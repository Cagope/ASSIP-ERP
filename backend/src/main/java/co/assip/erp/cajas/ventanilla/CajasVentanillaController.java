package co.assip.erp.cajas.ventanilla;

import co.assip.erp.cajas.ventanilla.dto.CajaVentanillaEstadoDTO;
import co.assip.erp.cajas.ventanilla.dto.CajaVentanillaMovimientoDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/cajas/ventanilla")
@RequiredArgsConstructor
public class CajasVentanillaController {

    private final CajasVentanillaService service;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;

    // Estado actual de caja y ventanilla.
    @GetMapping("/actual")
    public ResponseEntity<CajaVentanillaEstadoDTO> obtenerEstadoActual(
            HttpServletRequest request
    ) {
        CajaVentanillaEstadoDTO estado = service.obtenerEstadoActual();

        registrar(
                "CONSULTAR ESTADO CAJA VENTANILLA",
                "CONSULTAR ESTADO CAJA VENTANILLA: " + identificarCaja(estado)
                        + "; saldo caja interna=" + monto(estado.getSaldoCajaInterna())
                        + "; saldo ventanilla=" + monto(estado.getSaldoVentanilla())
                        + "; efectivo total=" + monto(estado.getEfectivoTotal()) + ".",
                request
        );

        return ResponseEntity.ok(estado);
    }

    // Traslado de efectivo entre caja interna y ventanilla.
    @PostMapping("/trasladar")
    public ResponseEntity<CajaVentanillaEstadoDTO> trasladar(
            @RequestBody CajaVentanillaMovimientoDTO dto,
            HttpServletRequest request
    ) {
        CajaVentanillaEstadoDTO estado = service.trasladar(dto);

        String direccion = "CAJA_A_VENTANILLA".equalsIgnoreCase(dto.getTipoMovimiento())
                ? "CAJA A VENTANILLA"
                : "VENTANILLA A CAJA";

        registrar(
                "TRASLADAR EFECTIVO CAJA VENTANILLA",
                "TRASLADAR EFECTIVO CAJA VENTANILLA: " + identificarCaja(estado)
                        + "; dirección=" + direccion
                        + "; valor=" + monto(dto.getValor())
                        + "; observación=" + texto(dto.getObservacion())
                        + "; saldo caja interna resultante=" + monto(estado.getSaldoCajaInterna())
                        + "; saldo ventanilla resultante=" + monto(estado.getSaldoVentanilla()) + ".",
                request
        );

        return ResponseEntity.ok(estado);
    }

    private void registrar(String accion, String descripcion, HttpServletRequest request) {
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CAJAS",
                accion,
                descripcion,
                request
        );
    }

    private String identificarCaja(CajaVentanillaEstadoDTO estado) {
        return "caja=" + texto(estado.getCodigoCaja())
                + " - " + texto(estado.getDescripcionCaja())
                + "; fecha jornada=" + estado.getFechaContable()
                + "; tipo=" + texto(estado.getTipoCaja())
                + "; estado=" + texto(estado.getEstadoProvision());
    }

    private String texto(String valor) {
        return valor == null || valor.isBlank() ? "NO INFORMADO" : valor.trim();
    }

    private String monto(BigDecimal valor) {
        return valor == null ? "0" : valor.toPlainString();
    }
}
