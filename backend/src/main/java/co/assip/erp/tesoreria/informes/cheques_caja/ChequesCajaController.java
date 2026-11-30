package co.assip.erp.tesoreria.informes.cheques_caja;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import org.springframework.web.bind.annotation.*;

import co.assip.erp.tesoreria.informes.cheques_caja.dto.*;
import java.util.List;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.util.Map;

@RestController
@RequestMapping("/tesoreria/informes/cheques-caja")
public class ChequesCajaController {

    private static final String PERMISO_VIEW =
            "TESORERIA_MOVIMIENTOS_FONDOS_VIEW";

    private final ChequesCajaService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public ChequesCajaController(
            ChequesCajaService service,
            UsuarioSesionService usuarioSesionService,
            AccessValidator accessValidator,
            LogEventoService logEventoService
    ) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
    }

    private List<Integer> agenciasAutorizadas() {
        validarAcceso();
        var agencias = SecurityUtils.getAgencias();
        if (agencias.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sin agencias autorizadas.");
        return agencias;
    }

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        return service.agencias(agenciasAutorizadas());
    }

    @GetMapping("/cajas")
    public List<Map<String, Object>> cajas() {
        return service.cajas(agenciasAutorizadas());
    }

    @GetMapping("/bancos")
    public List<Map<String, Object>> bancos() {
        agenciasAutorizadas();
        return service.bancos();
    }

    @PostMapping("/consultar")
    public ChequesCajaResponseDTO consultar(@RequestBody ChequesCajaRequestDTO filtros, HttpServletRequest request) {
        var agencias = agenciasAutorizadas();
        int agencia = filtros.agencia() == null ? 0 : filtros.agencia();
        long caja = filtros.caja() == null ? 0 : filtros.caja();
        int banco = filtros.banco() == null ? 0 : filtros.banco();
        String estado = filtros.estado() == null ? "RECIBIDO" : filtros.estado();
        if (agencia != 0 && !agencias.contains(agencia)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada.");
        }
        var seleccion = agencia == 0 ? agencias : List.of(agencia);
        String nombreAgencia = agencia == 0 ? "TODAS LAS AUTORIZADAS" : service.agencias(seleccion).stream()
            .map(a -> a.get("codigoAgencia").toString()).findFirst().orElseThrow();
        String nombreCaja = caja == 0 ? "TODAS" : service.cajas(seleccion).stream()
            .filter(c -> ((Number)c.get("idCaja")).longValue() == caja)
            .map(c -> c.get("codigoAgencia") + "-" + c.get("codigoCaja") + " - " + c.get("nombreCaja"))
            .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Caja no autorizada."));
        String nombreBanco = banco == 0 ? "TODOS" : service.bancos().stream()
            .filter(c -> ((Number)c.get("codigoBanco")).intValue() == banco)
            .map(c -> banco + " - " + c.get("nombreBanco")).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Banco no disponible."));
        if (!List.of("TODOS", "RECIBIDO", "CONSIGNADO").contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado no válido.");
        }
        var resultado = service.consultar(agencia, caja, banco, estado, agencias);
        var r = resultado.resumen();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "TESORERIA", "CONSULTAR CHEQUES EN CAJA",
            "Agencia=" + nombreAgencia + " | Caja=" + nombreCaja + " | Banco emisor=" + nombreBanco
            + " | Estado=" + estado + " | Cantidad cheques=" + r.total()
            + " | Recibidos=" + r.recibidos() + " | Valor recibido=" + r.valorRecibidos()
            + " | Consignados=" + r.consignados() + " | Valor consignado=" + r.valorConsignados()
            + " | Sin confirmación=" + r.sinConfirmacion() + " | Valor sin confirmación=" + r.valorSinConfirmacion()
            + " | Valor total=" + r.valorTotal(), request);
        return resultado;
    }

    private void validarAcceso() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, PERMISO_VIEW);
    }
}
