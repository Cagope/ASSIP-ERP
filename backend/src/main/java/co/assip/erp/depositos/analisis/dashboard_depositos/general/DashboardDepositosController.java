package co.assip.erp.depositos.analisis.dashboard_depositos.general;

import co.assip.erp.depositos.analisis.dashboard_depositos.general.dto.DashboardDepositosRequestDTO;
import co.assip.erp.depositos.analisis.dashboard_depositos.general.dto.DashboardDepositosResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/depositos/analisis/dashboard-depositos")
@RequiredArgsConstructor
public class DashboardDepositosController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_DASHBOARD_VIEW";

    private final DashboardDepositosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @PostMapping
    public DashboardDepositosResponseDTO consultar(
            @RequestBody DashboardDepositosRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarConsulta();

        DashboardDepositosResponseDTO respuesta = service.consultar(request);

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                "CONSULTAR DASHBOARD DEPOSITOS",
                "CONSULTA DASHBOARD DEPOSITOS: fecha corte="
                        + (request != null ? request.getFechaCorte() : null),
                httpRequest
        );

        return respuesta;
    }

    // =========================================================
    // SEGURIDAD
    // =========================================================

    private void validarConsulta() {
        accessValidator.validarAcceso(
                usuarioActual(),
                PERMISO_VIEW
        );
    }

    private Usuario usuarioActual() {
        Usuario usuarioActual = new Usuario();

        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        return usuarioActual;
    }
}