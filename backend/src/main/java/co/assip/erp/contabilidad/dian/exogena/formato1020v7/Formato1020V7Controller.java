package co.assip.erp.contabilidad.dian.exogena.formato1020v7;

import co.assip.erp.contabilidad.dian.exogena.formato1020v7.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/contabilidad/dian/exogena/formato-1020-v7")
@RequiredArgsConstructor
public class Formato1020V7Controller {
    private final Formato1020V7Service service;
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
    public List<Map<String, Object>> periodos(@RequestParam Integer idAgencia) {
        validar();
        return service.periodos(idAgencia);
    }

    @PostMapping("/consultar")
    public Formato1020V7ResponseDTO consultar(@RequestBody Formato1020V7RequestDTO r,
                                             HttpServletRequest http) {
        validar();
        var resultado = service.consultar(r);
        String descripcion = "Formato=1020 V7 | Agencia=" + resultado.codigoAgencia()
            + " | Periodo=" + String.format("%04d-%02d", r.anio(), r.mes())
            + " | Version=" + r.version()
            + " | Registros=" + resultado.detalle().size();
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD",
            "CONSULTAR FORMATO 1020 V7", descripcion, http);
        return resultado;
    }
}
