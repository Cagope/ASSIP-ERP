package co.assip.erp.cartera.analisis.cosechas;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;


import co.assip.erp.cartera.analisis.cosechas.dto.CosechaCatalogoDTO;
import co.assip.erp.cartera.analisis.cosechas.dto.CosechaCorteDTO;
import co.assip.erp.cartera.analisis.cosechas.dto.CosechaDetalleDTO;
import co.assip.erp.cartera.analisis.cosechas.dto.CosechaResumenDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/cartera/analisis/cosechas")
@RequiredArgsConstructor
public class AnalisisCosechasController {

    private static final String PERMISO_VIEW = "CARTERA_ANALISIS_VIEW";
    private final LogEventoService logEventoService;
    private final HttpServletRequest httpRequest;


    private final AnalisisCosechasService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // CORTES
    // =========================================================

    @GetMapping("/cortes")
    public ResponseEntity<List<CosechaCorteDTO>> listarCortes() {

        validarAcceso();

        return ResponseEntity.ok(
                service.listarCortes()
        );
    }

    // =========================================================
    // AGENCIAS
    // =========================================================

    @GetMapping("/agencias")
    public ResponseEntity<List<CosechaCatalogoDTO>> listarAgencias() {

        validarAcceso();

        return ResponseEntity.ok(
                service.listarAgencias()
        );
    }

    // =========================================================
    // LÍNEAS
    // =========================================================

    @GetMapping("/lineas")
    public ResponseEntity<List<CosechaCatalogoDTO>> listarLineas() {

        validarAcceso();

        return ResponseEntity.ok(
                service.listarLineas()
        );
    }

    // =========================================================
    // ANALIZAR
    // =========================================================

    @GetMapping("/analizar")
    public ResponseEntity<CosechaResumenDTO> analizar(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate cosechaDesde,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate cosechaHasta,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate hastaCorte,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito
    ) {

        validarAcceso();

        return auditar("Consultó el análisis del informe Análisis de cosechas.", ResponseEntity.ok(
                service.analizar(
                        cosechaDesde,
                        cosechaHasta,
                        hastaCorte,
                        idAgencia,
                        idLineaCredito
                )
        ));
    }

    // =========================================================
    // DETALLE / INFORME DETALLADO
    // =========================================================

    @GetMapping("/detalle")
    public ResponseEntity<List<CosechaDetalleDTO>> listarDetalle(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate cosecha,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam
            String indicador,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito
    ) {

        validarAcceso();

        return auditar("Consultó el detalle del informe Análisis de cosechas.", ResponseEntity.ok(
                service.listarDetalle(
                        cosecha,
                        fechaCorte,
                        indicador,
                        idAgencia,
                        idLineaCredito
                )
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
                "fechaInicial", "fechaFinal", "periodoDesde", "periodoHasta"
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
                "CONSULTAR ANALISIS DE COSECHAS",
                detalle.toString(),
                httpRequest
        );
        return resultado;
    }
}