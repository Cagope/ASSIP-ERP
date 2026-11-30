package co.assip.erp.cdat.analisis.dashboard_cdat;

import co.assip.erp.cdat.analisis.dashboard_cdat.dto.DashboardCdatResponseDTO;
import co.assip.erp.cdat.analisis.dashboard_cdat.dto.DashboardCdatVencimientoDetalleDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/cdat/analisis/dashboard-cdat")
@RequiredArgsConstructor
public class DashboardCdatController {

    private static final String PERMISO_VIEW =
            "CDAT_DASHBOARD_VIEW";

    private final DashboardCdatService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    // =========================================================
    // DASHBOARD ACTUAL
    // =========================================================

    @GetMapping("/consultar")
    public DashboardCdatResponseDTO consultar(HttpServletRequest request) {

        validarConsulta();

        DashboardCdatResponseDTO resultado = service.consultar();

        String descripcion = "CONSULTAR DASHBOARD CDAT: alcance=CONSOLIDADO; "
                + "CDAT activos=" + resultado.getResumen().getTotalCdats()
                + "; capital captado=" + resultado.getResumen().getValorTotalCaptado()
                + "; asociados=" + resultado.getResumen().getTotalAsociados()
                + "; vencen próximos 30 días=" + resultado.getResumen().getVencen30Dias()
                + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "CONSULTAR DASHBOARD CDAT",
                descripcion,
                request
        );

        return resultado;
    }

    // =========================================================
    // DETALLE DE PRÓXIMOS VENCIMIENTOS
    // =========================================================

    @GetMapping("/vencimientos/detalle")
    public List<DashboardCdatVencimientoDetalleDTO>
    consultarVencimientosDetalle(
            @RequestParam String rango,
            HttpServletRequest request
    ) {

        validarConsulta();

        List<DashboardCdatVencimientoDetalleDTO> detalle =
                service.consultarVencimientosDetalle(rango);

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "CONSULTAR DETALLE VENCIMIENTOS CDAT",
                "CONSULTAR DETALLE VENCIMIENTOS CDAT: rango="
                        + rango.trim().toUpperCase()
                        + "; registros=" + detalle.size() + ".",
                request
        );

        return detalle;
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