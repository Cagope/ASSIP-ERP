package co.assip.erp.sarlaft.informes.personas_desactualizadas;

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
@RequestMapping("/sarlaft/informes/personas-desactualizadas")
public class PersonasDesactualizadasController {
    private final PersonasDesactualizadasService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public PersonasDesactualizadasController(PersonasDesactualizadasService service,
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
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
        Map<String, Object> filtrosAplicados = filtros != null ? filtros : Map.of();
        List<?> resultados = service.consultar(filtrosAplicados);

        String fechaCorte = LocalDate.now().toString();
        Object fechaSolicitada = filtrosAplicados.get("fechaCorte");
        if (fechaSolicitada != null && !fechaSolicitada.toString().isBlank()) {
            fechaCorte = fechaSolicitada.toString();
        }

        String estado = String.valueOf(filtrosAplicados.getOrDefault("estado", ""));
        if (!"ACTUALIZADO".equals(estado) && !"DESACTUALIZADO".equals(estado)) {
            estado = "TODOS";
        }

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "SARLAFT",
                "CONSULTAR PERSONAS DESACTUALIZADAS",
                "Informe=Personas Desactualizadas | Fecha corte=" + fechaCorte
                        + " | Estado=" + estado
                        + " | Registros=" + resultados.size(),
                request
        );

        return ResponseEntity.ok(resultados);
    }
}
