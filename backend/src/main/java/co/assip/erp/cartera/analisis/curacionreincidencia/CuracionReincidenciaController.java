package co.assip.erp.cartera.analisis.curacionreincidencia;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;


import co.assip.erp.cartera.analisis.curacionreincidencia.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/cartera/analisis/curacion-reincidencia")
@RequiredArgsConstructor
public class CuracionReincidenciaController {

    private static final String PERMISO_VIEW = "CARTERA_ANALISIS_VIEW";
    private final LogEventoService logEventoService;
    private final HttpServletRequest httpRequest;


    private final CuracionReincidenciaService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    @GetMapping("/control")
    public CuracionReincidenciaControlDTO control() {

        validarAcceso();

        return service.control();
    }

    @GetMapping("/resumen")
    public CuracionReincidenciaResumenDTO resumen(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoDesde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoHasta,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String edadEntrada
    ) {

        validarAcceso();

        return auditar("Consultó el informe Curación y Reincidencia.", service.resumen(
                periodoDesde,
                periodoHasta,
                idAgencia,
                idLineaCredito,
                edadEntrada
        ));
    }

    @GetMapping("/periodos")
    public List<CuracionReincidenciaPeriodoDTO> periodos(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoDesde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoHasta,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String edadEntrada
    ) {

        validarAcceso();

        return service.periodos(
                periodoDesde,
                periodoHasta,
                idAgencia,
                idLineaCredito,
                edadEntrada
        );
    }

    @GetMapping("/agencias")
    public List<CuracionReincidenciaSegmentoDTO> agencias(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoDesde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoHasta,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String edadEntrada
    ) {

        validarAcceso();

        return service.agencias(
                periodoDesde,
                periodoHasta,
                idAgencia,
                idLineaCredito,
                edadEntrada
        );
    }

    @GetMapping("/lineas")
    public List<CuracionReincidenciaSegmentoDTO> lineas(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoDesde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoHasta,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String edadEntrada
    ) {

        validarAcceso();

        return service.lineas(
                periodoDesde,
                periodoHasta,
                idAgencia,
                idLineaCredito,
                edadEntrada
        );
    }

    @GetMapping("/edades-entrada")
    public List<CuracionReincidenciaEdadEntradaDTO> edadesEntrada(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoDesde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoHasta,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String edadEntrada
    ) {

        validarAcceso();

        return service.edadesEntrada(
                periodoDesde,
                periodoHasta,
                idAgencia,
                idLineaCredito,
                edadEntrada
        );
    }

    @GetMapping("/distribucion-cura")
    public List<CuracionReincidenciaDistribucionCuraDTO> distribucionCura(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoDesde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoHasta,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String edadEntrada
    ) {

        validarAcceso();

        return service.distribucionCura(
                periodoDesde,
                periodoHasta,
                idAgencia,
                idLineaCredito,
                edadEntrada
        );
    }

    @GetMapping("/primera-reincidencia")
    public List<CuracionReincidenciaPrimeraReincidenciaDTO> primeraReincidencia(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoDesde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoHasta,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String edadEntrada
    ) {

        validarAcceso();

        return service.primeraReincidencia(
                periodoDesde,
                periodoHasta,
                idAgencia,
                idLineaCredito,
                edadEntrada
        );
    }

    @GetMapping("/detalle")
    public List<CuracionReincidenciaDetalleDTO> detalle(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoDesde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate periodoHasta,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String edadEntrada,

            @RequestParam(defaultValue = "TODOS")
            String indicador
    ) {

        validarAcceso();

        return auditar("Consultó el detalle del informe Curación y Reincidencia.", service.detalle(
                periodoDesde,
                periodoHasta,
                idAgencia,
                idLineaCredito,
                edadEntrada,
                indicador
        ));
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
                "fechaInicial", "fechaFinal", "periodoDesde", "periodoHasta", "edadEntrada"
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
                "CONSULTAR CURACION Y REINCIDENCIA",
                detalle.toString(),
                httpRequest
        );
        return resultado;
    }
}