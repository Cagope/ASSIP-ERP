package co.assip.erp.sarlaft.informes.regla003;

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
import java.time.LocalDate;

@RestController
@RequestMapping("/sarlaft/informes/regla-003")
public class Regla003Controller {
    private static final String PERMISO_INFORMES_VIEW = "SARLAFT_INFORMES_VIEW";
    private final Regla003Service service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public Regla003Controller(Regla003Service service,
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

        // Misma fecha efectiva que utiliza el servicio cuando no llega el filtro.
        String fechaCorte = LocalDate.now().toString();
        if (filtros != null && filtros.get("fechaCorte") != null) {
            String valor = filtros.get("fechaCorte").toString().trim();
            if (!valor.isEmpty()) {
                fechaCorte = valor;
            }
        }

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "SARLAFT",
                "CONSULTAR REGLA 003",
                "Informe=Regla 003 | Fecha corte=" + fechaCorte
                        + " | Registros=" + resultados.size(),
                request
        );

        return ResponseEntity.ok(resultados);
    }
}
