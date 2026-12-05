package co.assip.erp.contabilidad.dian.exogena.formato1019v9;

import co.assip.erp.contabilidad.dian.exogena.formato1019v9.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/contabilidad/dian/exogena/formato1019v9")
@RequiredArgsConstructor
public class Formato1019V9Controller {
    private final Formato1019V9Service service;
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

    @PostMapping("/consultar")
    public Formato1019V9ResponseDTO consultar(@RequestBody Formato1019V9RequestDTO r,
                                             HttpServletRequest http) {
        validar();
        var resultado = service.consultar(r);
        String descripcion = "Formato=1019 V9 | Agencia=" + ("00".equals(resultado.codigoAgencia())
                ? "00 - TODAS LAS AGENCIAS AUTORIZADAS"
                : resultado.codigoAgencia())
            + " | Año=" + r.anio() + " | Mes=" + r.mes()
            + " | Tope saldos=" + r.topeSaldos().toPlainString()
            + " | Tope créditos=" + r.topeMovimientosCredito().toPlainString()
            + " | Registros=" + resultado.detalle().size();
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD",
            "CONSULTAR FORMATO 1019 V9", descripcion, http);
        return resultado;
    }
}
