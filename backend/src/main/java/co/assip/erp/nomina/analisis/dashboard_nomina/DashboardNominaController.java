package co.assip.erp.nomina.analisis.dashboard_nomina;

import co.assip.erp.nomina.analisis.dashboard_nomina.dto.DashboardNominaResponseDTO;
import co.assip.erp.nomina.analisis.dashboard_nomina.dto.DistribucionSalarialDTO;
import co.assip.erp.nomina.analisis.dashboard_nomina.dto.AlertasNominaDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/nomina/analisis/dashboard-nomina")
@RequiredArgsConstructor
public class DashboardNominaController {
    private final DashboardNominaService service;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        validarAcceso();
        return service.agencias();
    }

    @GetMapping("/general")
    public DashboardNominaResponseDTO general(
            @RequestParam(required = false) Integer idAgencia, HttpServletRequest http) {
        validarAcceso();
        var datos = service.consultar(idAgencia);
        String agencias = service.agencias().stream()
                .filter(a -> idAgencia == null || idAgencia == 0 ||
                        idAgencia.equals(a.get("id_agencia")))
                .map(a -> a.get("codigo_agencia").toString())
                .collect(Collectors.joining(", "));
        String descripcion = "Pestaña=General | Agencias=" + agencias
                + " | Empleados activos=" + datos.empleadosActivos()
                + " | Contratos activos=" + datos.contratosActivos()
                + " | Salarios base=" + datos.salariosMensuales();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "NOMINA",
                "CONSULTAR DASHBOARD NOMINA", descripcion, http);
        return datos;
    }

    @GetMapping("/distribucion-salarial")
    public DistribucionSalarialDTO distribucionSalarial(
            @RequestParam(required = false) Integer idAgencia, HttpServletRequest http) {
        validarAcceso();
        var datos = service.distribucionSalarial(idAgencia);
        String agencias = service.agencias().stream()
                .filter(a -> idAgencia == null || idAgencia == 0 ||
                        idAgencia.equals(a.get("id_agencia")))
                .map(a -> a.get("codigo_agencia").toString())
                .collect(Collectors.joining(", "));
        String descripcion = "Pestaña=Distribución salarial | Agencias=" + agencias
                + " | Empleados=" + datos.empleados()
                + " | Contratos=" + datos.contratos()
                + " | Salarios base=" + datos.salariosMensuales();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "NOMINA",
                "CONSULTAR DASHBOARD NOMINA", descripcion, http);
        return datos;
    }

    @GetMapping("/alertas")
    public AlertasNominaDTO alertas(
            @RequestParam(required = false) Integer idAgencia, HttpServletRequest http) {
        validarAcceso();
        var datos = service.alertas(idAgencia);
        String agencias = service.agencias().stream()
                .filter(a -> idAgencia == null || idAgencia == 0 ||
                        idAgencia.equals(a.get("id_agencia")))
                .map(a -> a.get("codigo_agencia").toString())
                .collect(Collectors.joining(", "));
        String descripcion = "Pestaña=Alertas | Agencias=" + agencias
                + " | Alertas=" + datos.totalAlertas();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "NOMINA",
                "CONSULTAR DASHBOARD NOMINA", descripcion, http);
        return datos;
    }

    private void validarAcceso() {
        var usuario = usuarioRepository.findById(usuarioSesionService.idUsuario())
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException("Usuario no activo."));
        accessValidator.validarAcceso(usuario, "NOMINA_INFORMES_VIEW");
    }
}
