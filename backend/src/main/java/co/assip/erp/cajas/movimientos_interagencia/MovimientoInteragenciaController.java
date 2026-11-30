package co.assip.erp.cajas.movimientos_interagencia;

import co.assip.erp.cajas.movimientos_interagencia.dto.MovimientoInteragenciaCuentaDTO;
import co.assip.erp.cajas.movimientos_interagencia.dto.MovimientoInteragenciaPreviewDTO;
import co.assip.erp.cajas.movimientos_interagencia.dto.MovimientoInteragenciaRequestDTO;
import co.assip.erp.cajas.movimientos_interagencia.dto.MovimientoInteragenciaResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/cajas/movimientos_interagencia")
@RequiredArgsConstructor
public class MovimientoInteragenciaController {

    private final MovimientoInteragenciaService service;
    private final LogEventoService logEventoService;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;

    private static final String PERMISO_CONSULTAR = "CAJAS_MOVIMIENTOS_INTERAGENCIA_VIEW";
    private static final String PERMISO_EJECUTAR = "CAJAS_MOVIMIENTOS_INTERAGENCIA_EXECUTE";

    @GetMapping("/buscar-cuentas")
    public List<MovimientoInteragenciaCuentaDTO> buscarCuentas(

            @RequestParam Integer idAgenciaCaja,

            @RequestParam(required = false) String documento,

            @RequestParam(required = false) String nombres,

            @RequestParam(required = false) String primerApellido,

            @RequestParam(required = false) String segundoApellido
    ) {

        validarPermisoYAgencia(PERMISO_CONSULTAR, idAgenciaCaja);
        return service.buscarCuentas(
                idAgenciaCaja,
                documento,
                nombres,
                primerApellido,
                segundoApellido
        );
    }

    @PostMapping("/preview")
    public MovimientoInteragenciaPreviewDTO preview(
            @RequestBody MovimientoInteragenciaRequestDTO request
    ) {
        validarPermisoYAgencia(PERMISO_CONSULTAR, request.getIdAgenciaCaja());
        return service.preview(request);
    }

    @PostMapping("/aplicar")
    public MovimientoInteragenciaResponseDTO aplicar(
            @RequestBody MovimientoInteragenciaRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarPermisoYAgencia(PERMISO_EJECUTAR, request.getIdAgenciaCaja());
        MovimientoInteragenciaResponseDTO respuesta = service.aplicar(request);

        String detalleCheques = request.getCheques() == null ? "" : request.getCheques().stream()
                .filter(cheque -> cheque != null && cheque.getValorCheque() != null
                        && cheque.getValorCheque().signum() > 0)
                .map(cheque -> "banco=" + cheque.getCodigoBanco()
                        + ", número=" + cheque.getNumeroCheque()
                        + ", valor=" + cheque.getValorCheque())
                .collect(java.util.stream.Collectors.joining(" | "));

        String descripcion = "APLICAR MOVIMIENTO INTERAGENCIA: agencia caja="
                + String.format("%02d", respuesta.getIdAgenciaCaja())
                + "; agencia cuenta=" + String.format("%02d", respuesta.getIdAgenciaCuenta())
                + "; caja=" + request.getIdCaja()
                + "; cuenta=" + respuesta.getCodigoCuenta()
                + "; documento=" + respuesta.getDocumento()
                + "; titular=" + respuesta.getNombreAsociado()
                + "; fecha contable=" + respuesta.getFechaContable()
                + "; operación=" + request.getCodigoOperacion()
                + "; tipo movimiento=" + respuesta.getTipoMovimiento()
                + "; soporte=" + request.getTipoComprobante() + "-" + request.getNumeroComprobante()
                + "; naturaleza=" + respuesta.getNaturaleza()
                + "; efectivo=" + respuesta.getValorEfectivo()
                + "; cheques=" + respuesta.getValorCheques()
                + (detalleCheques.isEmpty() ? "" : "; detalle cheques=" + detalleCheques)
                + "; total=" + respuesta.getValorTotal()
                + "; saldo anterior=" + respuesta.getSaldoAnterior()
                + "; saldo final=" + respuesta.getSaldoFinal()
                + "; movimientos caja=" + respuesta.getMovimientosCaja();

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CAJAS",
                "APLICAR MOVIMIENTO INTERAGENCIA",
                descripcion,
                httpRequest
        );
        return respuesta;
    }
    /** Valida la autorización funcional con los roles vigentes del usuario. */
    private void validarPermiso(String permiso) {
        Integer idUsuario = usuarioSesionService.idUsuario();
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException(
                        "El usuario autenticado no está activo."
                ));
        accessValidator.validarAcceso(usuario, permiso);
    }

    /** Restringe la operación a las agencias autorizadas en la sesión. */
    private void validarPermisoYAgencia(String permiso, Integer idAgencia) {
        validarPermiso(permiso);
        usuarioSesionService.validarAgencia(idAgencia);
    }
}