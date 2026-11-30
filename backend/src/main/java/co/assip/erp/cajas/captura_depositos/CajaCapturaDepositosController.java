package co.assip.erp.cajas.captura_depositos;

import co.assip.erp.cajas.captura_depositos.dto.CajaCapturaDepositosCuentaDTO;
import co.assip.erp.cajas.captura_depositos.dto.CajaCapturaDepositosPreviewDTO;
import co.assip.erp.cajas.captura_depositos.dto.CajaCapturaDepositosRequestDTO;
import co.assip.erp.cajas.captura_depositos.dto.CajaCapturaDepositosResponseDTO;
import co.assip.erp.cajas.captura_depositos.dto.CajaCapturaDepositosBancoDTO;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cajas/captura_depositos")
@RequiredArgsConstructor
public class CajaCapturaDepositosController {

    private final CajaCapturaDepositosService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;

    private static final String PERMISO_CONSULTAR = "CAJAS_CAPTURA_DEPOSITOS_VIEW";
    private static final String PERMISO_EJECUTAR = "CAJAS_CAPTURA_DEPOSITOS_EXECUTE";
    private final CajaCapturaDepositosRepository repository;
    private final LogEventoService logEventoService;

    @GetMapping("/cuenta/{idCuentaAhorro}")
    public CajaCapturaDepositosCuentaDTO obtenerCuenta(
            @PathVariable Long idCuentaAhorro,
            HttpServletRequest httpRequest
    ) {
        validarPermiso(PERMISO_CONSULTAR);
        CajaCapturaDepositosCuentaDTO cuenta = repository.obtenerCuenta(idCuentaAhorro);
        if (cuenta != null) {
            auditar("CONSULTAR CUENTA CAPTURA DEPOSITOS",
                    "cuenta=" + dato(cuenta.getCodigoCuenta())
                    + "; documento=" + dato(cuenta.getDocumento())
                    + "; titular=" + dato(cuenta.getNombreAsociado())
                    + "; saldo=" + cuenta.getSaldoActual() + ".", httpRequest);
        }
        return cuenta;
    }

    @GetMapping("/buscar-cuentas")
    public java.util.List<CajaCapturaDepositosCuentaDTO> buscarCuentas(
            @RequestParam Integer idAgencia,
            @RequestParam(required = false) String documento,
            @RequestParam(required = false) String nombres,
            @RequestParam(required = false) String primerApellido,
            @RequestParam(required = false) String segundoApellido
    ) {
        validarPermisoYAgencia(PERMISO_CONSULTAR, idAgencia);
        return repository.buscarCuentas(
                idAgencia,
                documento,
                nombres,
                primerApellido,
                segundoApellido
        );
    }

    @GetMapping("/tipos_movimiento")
    public java.util.List<co.assip.erp.depositos.movimientos.cuentasahorro.dto.TipoMovimientoDTO> listarTiposMovimiento(HttpServletRequest httpRequest) {
        validarPermiso(PERMISO_CONSULTAR);
        var tipos = repository.listarTiposMovimientoCaja();
        auditar("CONSULTAR TIPOS MOVIMIENTO CAPTURA DEPOSITOS",
                "tipos disponibles=" + (tipos == null ? 0 : tipos.size()) + ".", httpRequest);
        return tipos;
    }

    @GetMapping("/bancos")
    public java.util.List<CajaCapturaDepositosBancoDTO> listarBancos(HttpServletRequest httpRequest) {
        validarPermiso(PERMISO_CONSULTAR);
        var bancos = repository.listarBancosActivos();
        auditar("CONSULTAR BANCOS CAPTURA DEPOSITOS",
                "bancos disponibles=" + (bancos == null ? 0 : bancos.size()) + ".", httpRequest);
        return bancos;
    }

    @PostMapping("/preview")
    public CajaCapturaDepositosPreviewDTO preview(
            @RequestBody CajaCapturaDepositosRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarPermisoYAgencia(PERMISO_CONSULTAR, request.getIdAgencia());
        CajaCapturaDepositosPreviewDTO resultado = service.preview(request);
        // Vista previa automática: no genera auditoría funcional por cada recálculo.
        return resultado;
    }

    @PostMapping("/aplicar")
    public CajaCapturaDepositosResponseDTO aplicar(
            @RequestBody CajaCapturaDepositosRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarPermisoYAgencia(PERMISO_EJECUTAR, request.getIdAgencia());
        CajaCapturaDepositosResponseDTO resultado = service.aplicar(request);
        StringBuilder detalleCheques = new StringBuilder();
        if (request.getCheques() != null) {
            for (var cheque : request.getCheques()) {
                if (detalleCheques.length() > 0) detalleCheques.append(" | ");
                detalleCheques.append("banco=").append(cheque.getCodigoBanco())
                        .append(", número=").append(dato(cheque.getNumeroCheque()))
                        .append(", valor=").append(cheque.getValorCheque());
            }
        }
        auditar("APLICAR CAPTURA DEPOSITOS",
                "cuenta=" + dato(resultado.getCodigoCuenta())
                + "; documento=" + dato(resultado.getDocumento())
                + "; titular=" + dato(resultado.getNombreAsociado())
                + "; fecha contable=" + resultado.getFechaContable()
                + "; operación=" + dato(request.getCodigoOperacion())
                + "; tipo movimiento=" + dato(request.getTipoMovimiento())
                + "; soporte=" + dato(request.getTipoComprobante()) + "-" + dato(request.getNumeroComprobante())
                + "; efectivo=" + request.getValorEfectivo()
                + "; cheques=" + request.getValorCheques()
                + "; transferencias=" + request.getValorTransferencias()
                + "; detalle cheques=" + (detalleCheques.length() == 0 ? "NINGUNO" : detalleCheques)
                + "; total=" + resultado.getValorTotal()
                + "; saldo anterior=" + resultado.getSaldoAnterior()
                + "; saldo final=" + resultado.getSaldoFinal() + ".", httpRequest);
        return resultado;
    }
    private void auditar(String accion, String descripcion, HttpServletRequest request) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CAJAS",
                accion, accion + ": " + descripcion, request);
    }

    private static String dato(String valor) {
        return valor == null || valor.isBlank() ? "TODOS" : valor.trim();
    }

    private static String codigoAgencia(java.util.List<CajaCapturaDepositosCuentaDTO> cuentas) {
        if (cuentas != null) {
            for (CajaCapturaDepositosCuentaDTO cuenta : cuentas) {
                if (cuenta.getCodigoAgencia() != null && !cuenta.getCodigoAgencia().isBlank()) {
                    return cuenta.getCodigoAgencia();
                }
            }
        }
        return "SIN RESULTADOS";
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