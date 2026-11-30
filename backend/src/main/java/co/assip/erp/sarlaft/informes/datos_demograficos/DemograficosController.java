package co.assip.erp.sarlaft.informes.demograficos;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.List;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
@RequestMapping("/sarlaft/informes/demograficos")
public class DemograficosController {
    private final DemograficosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public DemograficosController(DemograficosService service,
                                  UsuarioSesionService usuarioSesionService,
                                  AccessValidator accessValidator,
                                  LogEventoService logEventoService) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
    }

    @PostMapping
    public ResponseEntity<?> consultar(
            @RequestBody(required = false) Map<String, Object> filtros,
            HttpServletRequest request
    ) {
        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuarioActual, "SARLAFT_INFORMES_VIEW");
        Map<String, Object> filtrosAplicados = filtros != null ? filtros : Map.of();
        List<Map<String, Object>> resultados = service.consultar(filtrosAplicados);

        Object fechaSolicitada = filtrosAplicados.get("fecha");
        String fechaCorte = fechaSolicitada == null || fechaSolicitada.toString().isBlank()
                ? LocalDate.now().toString()
                : fechaSolicitada.toString().trim();

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "SARLAFT",
                "CONSULTAR DATOS DEMOGRAFICOS",
                "Informe=Datos Demográficos | Fecha corte=" + fechaCorte
                        + " | Registros=" + resultados.size(),
                request
        );

        return ResponseEntity.ok(resultados);
    }
}
