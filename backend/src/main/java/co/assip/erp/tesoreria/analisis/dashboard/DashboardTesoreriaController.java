package co.assip.erp.tesoreria.analisis.dashboard;

import co.assip.erp.tesoreria.analisis.dashboard.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tesoreria/analisis/dashboard")
@RequiredArgsConstructor
public class DashboardTesoreriaController {
    private static final String PERMISO_VIEW = "TESORERIA_ANALISIS_DASHBOARD_VIEW";
    private final DashboardTesoreriaService service;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping("/agencias")
    public List<Map<String,Object>> agencias() {
        validarAcceso();
        return service.agencias();
    }

    @PostMapping("/consultar")
    public DashboardTesoreriaResponseDTO consultar(@RequestBody DashboardTesoreriaRequestDTO request,
                                                    HttpServletRequest httpRequest) {
        var usuario = validarAcceso();
        var resultado = service.consultar(request, usuario);
        String agencias = resultado.agencias().stream()
                .map(a -> String.valueOf(a.get("codigo_agencia")))
                .collect(java.util.stream.Collectors.joining(", "));
        String descripcion = "Agencias=" + agencias + " | Corte=" + resultado.fechaCorte()
                + " | Estado=" + resultado.estado() + " | Caja=" + resultado.saldoCajaConocido()
                + " | Bancos=" + resultado.saldoBancosConocido()
                + " | Total efectivo=" + resultado.recursosConocidos();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "TESORERIA",
                "CONSULTAR DASHBOARD TESORERIA", descripcion, httpRequest);
        return resultado;
    }

    private co.assip.erp.seguridad.usuarios.Usuario validarAcceso() {
        var usuario = usuarioRepository.findById(usuarioSesionService.idUsuario())
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException("El usuario autenticado no está activo."));
        accessValidator.validarAcceso(usuario, PERMISO_VIEW);
        return usuario;
    }
}
