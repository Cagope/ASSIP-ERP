package co.assip.erp.sarlaft.informes.regla002;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/sarlaft/informes/regla-002")
public class Regla002Controller {
    private static final String PERMISO_INFORMES_VIEW = "SARLAFT_INFORMES_VIEW";
    private final Regla002Service service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public Regla002Controller(Regla002Service service,
                              UsuarioSesionService usuarioSesionService,
                              AccessValidator accessValidator,
                              LogEventoService logEventoService) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
    }

    @PostMapping
    public ResponseEntity<?> consultar(@RequestBody(required = false) Map<String, Object> filtros,
                                       HttpServletRequest request) {
        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuarioActual, PERMISO_INFORMES_VIEW);
        List<?> resultados = service.consultar(filtros);
        // El repositorio actual no aplica filtros de fecha; no registrar
        // fechas como si hubieran delimitado el resultado.
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "SARLAFT",
                "CONSULTAR REGLA 002 DOCUMENTO VS EDAD",
                "Informe=Regla 002 - Documento vs Edad | Registros=" + resultados.size(),
                request
        );
        return ResponseEntity.ok(resultados);
    }
}
