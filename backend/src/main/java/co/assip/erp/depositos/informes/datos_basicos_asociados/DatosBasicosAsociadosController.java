package co.assip.erp.depositos.informes.datos_basicos_asociados;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.util.Map;

@RestController
@RequestMapping("/depositos/informes/datos-basicos-asociados")
public class DatosBasicosAsociadosController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final DatosBasicosAsociadosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public DatosBasicosAsociadosController(
            DatosBasicosAsociadosService service,
            UsuarioSesionService usuarioSesionService,
            AccessValidator accessValidator,
            LogEventoService logEventoService
    ) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
    }

    @GetMapping("/formas-ahorro")
    public List<Map<String, Object>> listarFormasAhorro() {
        validarAcceso();
        return service.listarFormasAhorro(SecurityUtils.getAgencias());
    }

    @PostMapping("/consultar")
    public Map<String, Object> consultar(
            @RequestBody Map<String, Object> filtros,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        String agencia =
                filtros.getOrDefault("agencia", "0").toString();

        String fechaCorte =
                filtros.get("fechaCorte").toString();

        String codigoForma = filtros.getOrDefault("codigoForma", "0").toString();
        String tipoPersona = filtros.getOrDefault("tipoPersona", "0").toString();
        if (!List.of("0", "1", "2").contains(tipoPersona)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Tipo de persona inválido.");
        }
        String nombreTipoPersona = switch (tipoPersona) {
            case "1" -> "NATURAL";
            case "2" -> "JURIDICA";
            default -> "TODAS";
        };
        List<Integer> agencias = SecurityUtils.getAgencias();
        if (agencias.isEmpty() || (!"0".equals(agencia) && !agencias.contains(Integer.valueOf(agencia)))) {
            throw new SecurityException("Agencia no autorizada.");
        }

        java.time.LocalDate.parse(fechaCorte);
        Map<String,Object> resultado = service.consultar(fechaCorte, agencia, codigoForma, tipoPersona, agencias);
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(), "DEPOSITOS", "CONSULTAR DATOS BASICOS ASOCIADOS",
                "Fecha corte=" + fechaCorte + "; agencia=" + ("0".equals(agencia) ? "TODAS LAS AUTORIZADAS" : agencia)
                        + "; forma=" + ("0".equals(codigoForma) ? "TODAS" : codigoForma)
                        + "; tipo persona=" + nombreTipoPersona
                        + "; resumen=" + resultado.get("resumen"), httpRequest);
        return resultado;
    }

    private void validarAcceso() {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO_VIEW
        );
    }
}
