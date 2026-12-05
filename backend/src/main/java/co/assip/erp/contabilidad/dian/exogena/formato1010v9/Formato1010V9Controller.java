package co.assip.erp.contabilidad.dian.exogena.formato1010v9;

import co.assip.erp.contabilidad.dian.exogena.formato1010v9.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/contabilidad/dian/exogena/formato1010v9")
@RequiredArgsConstructor
public class Formato1010V9Controller {
    private final Formato1010V9Service service;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "CONTABILIDAD_VIEW");
    }

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        validar();
        return service.agencias();
    }

    @GetMapping("/periodos")
    public List<Map<String, Object>> periodos() {
        validar();
        return service.periodos();
    }

    @PostMapping("/consultar")
    public Formato1010V9ResponseDTO consultar(@RequestBody Formato1010V9RequestDTO r,
                                             HttpServletRequest http) {
        validar();
        var resultado = service.consultar(r);
        String mes = java.time.Month.of(r.mes()).getDisplayName(
            java.time.format.TextStyle.FULL, Locale.forLanguageTag("es-CO"))
            .toUpperCase(Locale.ROOT);
        String descripcion = "Formato=1010 V9 | Agencia=" + resultado.codigoAgencia()
            + " - " + resultado.nombreAgencia() + " | Año=" + r.anio()
            + " | Mes=" + mes + " | Asociados=" + resultado.asociados()
            + " | Total aportes=" + resultado.totalAportes().toPlainString();
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD",
            "CONSULTAR FORMATO 1010 V9", descripcion, http);
        return resultado;
    }
}
