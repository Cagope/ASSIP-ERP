package co.assip.erp.cartera.analisis.dashboard_cartera;

import co.assip.erp.cartera.analisis.dashboard_cartera.dto.DashboardCarteraRequestDTO;
import co.assip.erp.cartera.analisis.dashboard_cartera.dto.DashboardCarteraResponseDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/cartera/analisis/dashboard-cartera")
@RequiredArgsConstructor
public class DashboardCarteraController {

    private static final String PERMISO_VIEW =
            "CARTERA_DASHBOARD_VIEW";

    private final DashboardCarteraService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    // =========================================================
    // Consulta principal
    // =========================================================

    @PostMapping("/consultar")
    public ResponseEntity<DashboardCarteraResponseDTO> consultar(
            @RequestBody(required = false) DashboardCarteraRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarConsulta();

        DashboardCarteraResponseDTO resultado = service.consultar(request);

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CARTERA",
                "CONSULTAR DASHBOARD DE CARTERA",
                descripcionConsulta(request),
                httpRequest
        );

        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // Descripción funcional para auditoría
    // =========================================================

    private String descripcionConsulta(DashboardCarteraRequestDTO filtros) {
        StringBuilder descripcion = new StringBuilder("Consultó el Dashboard de Cartera");

        if (filtros == null) {
            return descripcion.append(" sin filtros adicionales.").toString();
        }

        agregarFiltro(descripcion, "fecha de corte", filtros.getFechaCorte());
        agregarFiltro(descripcion, "fecha desde", filtros.getFechaDesde());
        agregarFiltro(descripcion, "fecha hasta", filtros.getFechaHasta());
        agregarFiltro(descripcion, "agencia (ID)", filtros.getIdAgencia());
        agregarFiltro(descripcion, "línea de crédito (ID)", filtros.getIdLineaCredito());
        agregarFiltro(descripcion, "edad de riesgo", filtros.getEdadRiesgo());
        agregarFiltro(descripcion, "edad de mora", filtros.getEdadMora());
        agregarFiltro(descripcion, "estado de cartera", filtros.getCodigoEstadoCartera());
        agregarFiltro(descripcion, "estado jurídico", filtros.getCodigoEstadoJuridico());
        agregarFiltro(descripcion, "clasificación de crédito", filtros.getCodigoClasificacionCredito());
        agregarFiltro(descripcion, "garantía", filtros.getCodigoGarantiaCredito());

        return descripcion.append(".").toString();
    }

    private void agregarFiltro(StringBuilder descripcion, String nombre, Object valor) {
        if (valor == null || valor.toString().isBlank()) {
            return;
        }
        descripcion.append("; ").append(nombre).append(": ").append(valor);
    }

    // =========================================================
    // Seguridad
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