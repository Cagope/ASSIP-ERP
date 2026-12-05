package co.assip.erp.contabilidad.dian.exogena.formato1001concepto5059;

import co.assip.erp.contabilidad.dian.exogena.formato1001concepto5059.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/contabilidad/dian/exogena/formato1001concepto5059")
@RequiredArgsConstructor
public class Formato1001Concepto5059Controller {
    private final Formato1001Concepto5059Service service;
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
    public Formato1001Concepto5059ResponseDTO consultar(@RequestBody Formato1001Concepto5059RequestDTO r,
                                             HttpServletRequest http) {
        validar();
        var resultado = service.consultar(r);
        String descripcion = "Formato=1001 | Concepto=5059 | Agencia=" + resultado.codigoAgencia()
            + " - " + resultado.nombreAgencia() + " | Año=" + r.anio()
            + " | Tope=" + r.topeMinimo().toPlainString()
            + " | Asociados=" + resultado.asociados()
            + " | Total revalorización=" + resultado.totalRevalorizacion().toPlainString();
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD",
            "CONSULTAR FORMATO 1001 CONCEPTO 5059", descripcion, http);
        return resultado;
    }
}
