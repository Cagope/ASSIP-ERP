package co.assip.erp.sarlaft.informes.movimientos_inusuales;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.sarlaft.informes.movimientos_inusuales.dto.InformeMovimientosInusualesDTO;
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
@RequestMapping("/sarlaft/informes/movimientos-inusuales")
public class MovimientosInusualesController {
    private final MovimientosInusualesService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public MovimientosInusualesController(
            MovimientosInusualesService service,
            UsuarioSesionService usuarioSesionService,
            AccessValidator accessValidator,
            LogEventoService logEventoService
    ) {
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
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
        List<InformeMovimientosInusualesDTO> resultados = service.consultar(filtros);
        Map<String, Object> filtrosAplicados = filtros != null ? filtros : Map.of();

        String descripcion = "Informe=Movimientos Inusuales"
                + " | Fecha inicio=" + valorFiltro(filtrosAplicados.get("fecha_inicio"))
                + " | Fecha fin=" + valorFiltro(filtrosAplicados.get("fecha_fin"))
                + " | Registros=" + resultados.size();

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "SARLAFT",
                "CONSULTAR MOVIMIENTOS INUSUALES",
                descripcion,
                request
        );

        return ResponseEntity.ok(resultados);
    }
    private String valorFiltro(Object valor) {
        return valor == null || valor.toString().isBlank() ? "SIN DEFINIR" : valor.toString();
    }
}
