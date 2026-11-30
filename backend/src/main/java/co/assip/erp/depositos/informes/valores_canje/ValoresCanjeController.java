package co.assip.erp.depositos.informes.valores_canje;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import org.springframework.web.bind.annotation.*;

import co.assip.erp.depositos.informes.valores_canje.dto.*;
import java.util.List;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.util.Map;

@RestController
@RequestMapping("/depositos/informes/valores-canje")
public class ValoresCanjeController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final ValoresCanjeService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public ValoresCanjeController(
            ValoresCanjeService service,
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

    @GetMapping("/formas-ahorro")
    public List<Map<String, Object>> formas() {
        return service.formas(agenciasAutorizadas());
    }

    @PostMapping("/consultar")
    public ValoresCanjeResponseDTO consultar(@RequestBody ValoresCanjeRequestDTO filtros, HttpServletRequest request) {
        var agencias = agenciasAutorizadas();
        int agencia = filtros.agencia() == null ? 0 : filtros.agencia();
        String forma = filtros.codigoForma() == null ? "0" : filtros.codigoForma().trim();
        if (agencia != 0 && !agencias.contains(agencia)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada.");
        }
        var seleccion = agencia == 0 ? agencias : List.of(agencia);
        String nombreAgencia = agencia == 0 ? "TODAS LAS AUTORIZADAS" : service.agencias(seleccion).stream()
            .map(a -> a.get("codigoAgencia").toString()).findFirst().orElseThrow();
        String nombreForma = "0".equals(forma) ? "TODAS" : service.formas(seleccion).stream()
            .filter(f -> forma.equals(f.get("codigoForma")))
            .map(f -> forma + " - " + f.get("nombreForma")).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Forma no disponible."));
        var resultado = service.consultar(agencia, forma, agencias);
        var r = resultado.resumen();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "DEPOSITOS", "CONSULTAR VALORES EN CANJE",
            "CONSULTA VALORES EN CANJE: agencia=" + nombreAgencia + "; forma=" + nombreForma
            + "; titulares=" + r.titulares() + "; cuentas=" + r.cuentas() + "; cheques=" + r.cheques()
            + "; valor canje=" + r.valorCanje() + "; valor liberado=" + r.valorLiberado()
            + "; saldo pendiente=" + r.saldoPendiente(), request);
        return resultado;
    }

    private void validarAcceso() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, PERMISO_VIEW);
    }
}
