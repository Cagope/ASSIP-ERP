package co.assip.erp.cartera.analisis.rollforward;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;


import co.assip.erp.cartera.analisis.rollforward.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/cartera/analisis/roll-forward")
@RequiredArgsConstructor
public class RollForwardController {

    private static final String PERMISO_VIEW = "CARTERA_ANALISIS_VIEW";
    private final LogEventoService logEventoService;
    private final HttpServletRequest httpRequest;


    private final RollForwardService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // CORTES
    // =========================================================

    @GetMapping("/cortes")
    public List<RollForwardCorteDTO> listarCortes() {

        validarAcceso();

        return service.listarCortes();
    }

    // =========================================================
    // RESUMEN
    // =========================================================

    @GetMapping("/resumen")
    public RollForwardResumenDTO obtenerResumen(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte
    ) {

        validarAcceso();

        return auditar("Consultó el informe Roll Forward.", service.obtenerResumen(fechaCorte));
    }

    // =========================================================
    // RESUMEN HISTÓRICO
    // =========================================================

    @GetMapping("/resumen/historico")
    public List<RollForwardResumenDTO> listarHistoricoResumen() {

        validarAcceso();

        return service.listarHistoricoResumen();
    }

    // =========================================================
    // LÍNEAS
    // =========================================================

    @GetMapping("/lineas")
    public List<RollForwardLineaDTO> listarLineas(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte
    ) {

        validarAcceso();

        return service.listarLineas(fechaCorte);
    }

    // =========================================================
    // TIPOS DE MOVIMIENTO
    // =========================================================

    @GetMapping("/tipos-movimiento")
    public List<String> listarTiposMovimiento(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte
    ) {

        validarAcceso();

        return service.listarTiposMovimiento(fechaCorte);
    }

    // =========================================================
    // DETALLE
    // =========================================================

    @GetMapping("/detalle")
    public List<RollForwardDetalleDTO> listarDetalle(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            String tipoMovimiento,

            @RequestParam(required = false)
            Long idLineaCredito,

            @RequestParam(defaultValue = "false")
            boolean exportacion
    ) {

        validarAcceso();

        List<RollForwardDetalleDTO> resultado = service.listarDetalle(
                fechaCorte,
                tipoMovimiento,
                idLineaCredito
        );

        String descripcion = exportacion
                ? "Exportó a Excel el informe Roll Forward."
                : "Consultó el detalle del informe Roll Forward.";
        return auditar(descripcion, resultado);
    }

    // =========================================================
    // SEGURIDAD
    // =========================================================

    private void validarAcceso() {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO_VIEW
        );
    }

    // Auditoría funcional: solo registra consultas completadas correctamente.
    // La operación original se evalúa antes de llamar a este método.
    private <T> T auditar(String descripcion, T resultado) {
        StringBuilder detalle = new StringBuilder(descripcion);
        String[] filtros = {
                "fechaCorte", "fechaDesde", "fechaHasta", "cosechaDesde", "cosechaHasta",
                "hastaCorte", "cosecha", "idAgencia", "idLineaCredito", "indicador",
                "fechaInicial", "fechaFinal", "periodoDesde", "periodoHasta",
                "tipoMovimiento", "exportacion"
        };
        for (String filtro : filtros) {
            String valor = httpRequest.getParameter(filtro);
            if (valor != null && !valor.isBlank()) {
                detalle.append(" ").append(filtro).append(": ")
                        .append(valor.length() > 50 ? valor.substring(0, 50) : valor).append(";");
            }
        }
        String ruta = httpRequest.getRequestURI();
        if (ruta.contains("/persona/") || ruta.contains("/credito/")
                || ruta.contains("/bien/") || ruta.matches(".*/creditos/\\d+")) {
            detalle.append(" Recurso consultado: ").append(ruta).append(".");
        }
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CARTERA",
                "CONSULTAR ROLL FORWARD",
                detalle.toString(),
                httpRequest
        );
        return resultado;
    }
}