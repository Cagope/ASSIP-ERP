package co.assip.erp.contabilidad.dian.exogena.formato1026;

import co.assip.erp.contabilidad.dian.exogena.formato1026.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/contabilidad/dian/exogena/formato1026")
@RequiredArgsConstructor
public class Formato1026Controller {
    private final Formato1026Service service;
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
    public Formato1026ResponseDTO consultar(@RequestBody Formato1026RequestDTO r,
                                             HttpServletRequest http) {
        validar();
        var resultado = service.consultar(r);
        String descripcion = "Formato=1026 | Agencia=" + ("00".equals(resultado.codigoAgencia())
                ? "00 - TODAS LAS AGENCIAS AUTORIZADAS"
                : resultado.codigoAgencia())
            + " | Desde=" + r.fechaInicial() + " | Hasta=" + r.fechaFinal()
            + " | Tope=" + r.topeMinimo().toPlainString()
            + " | Registros=" + resultado.detalle().size();
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD",
            "CONSULTAR FORMATO 1026", descripcion, http);
        return resultado;
    }
}
