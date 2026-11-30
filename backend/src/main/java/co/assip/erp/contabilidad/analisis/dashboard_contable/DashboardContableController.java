
package co.assip.erp.contabilidad.analisis.dashboard_contable;

import co.assip.erp.contabilidad.analisis.dashboard_contable.dto.DashboardContableRequestDTO;
import co.assip.erp.contabilidad.analisis.dashboard_contable.dto.DashboardContableResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;

import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/contabilidad/analisis/dashboard-contable")
@RequiredArgsConstructor
public class DashboardContableController {

    private static final String PERMISO_VIEW =
            "CONTABILIDAD_VIEW";

    private final DashboardContableService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final UsuarioRepository usuarioRepository;
    private final LogEventoService logEventoService;

    // =========================================================
    // CONSULTA PRINCIPAL DE DASHBOARDS CONTABLES
    // =========================================================

    @PostMapping("/consultar")
    public ResponseEntity<DashboardContableResponseDTO> consultar(
            @RequestBody DashboardContableRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarConsulta(request);

        DashboardContableResponseDTO resultado =
                service.consultar(request);

        String descripcion = "Dashboard=" + resultado.getNombreDashboard()
                + " | Agencia=" + resultado.getCodigoAgencia() + " - " + resultado.getNombreAgencia()
                + " | Periodo=" + java.time.YearMonth.of(resultado.getAnio(), resultado.getMes())
                + " | Corte=" + resultado.getFechaCorte()
                + " | Estado=" + resultado.getEstadoPeriodo()
                + " | Agencias=" + resultado.getCantidadAgencias();
        if (resultado.getResumen() != null) {
            var r = resultado.getResumen();
            descripcion += " | Activo=" + r.getTotalActivo()
                    + " | Pasivo=" + r.getTotalPasivo()
                    + " | Patrimonio=" + r.getTotalPatrimonio()
                    + " | Resultado=" + r.getResultadoEjercicio();
        }
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CONTABILIDAD",
                "CONSULTAR DASHBOARD CONTABLE", descripcion, httpRequest);
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // SEGURIDAD
    // =========================================================

    @PostMapping("/referencia")
    public ResponseEntity<DashboardContableResponseDTO> consultarReferencia(
            @RequestBody DashboardContableRequestDTO request
    ) {
        validarConsulta(request);
        return ResponseEntity.ok(service.consultar(request));
    }

    private void validarConsulta(DashboardContableRequestDTO request) {
        Usuario usuario = usuarioRepository.findById(usuarioSesionService.idUsuario())
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException("El usuario autenticado no está activo."));
        accessValidator.validarAcceso(usuario, PERMISO_VIEW);
        if (request.getIdAgencia() == null) {
            accessValidator.validarAcceso(usuario,
                    "CONTABILIDAD_BALANCE_DETALLADO_MENSUAL_CONSOLIDADO_VIEW");
        }
    }
}
