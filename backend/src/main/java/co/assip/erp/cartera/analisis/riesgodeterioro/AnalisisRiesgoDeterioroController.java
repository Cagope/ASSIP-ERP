package co.assip.erp.cartera.analisis.riesgodeterioro;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;


import co.assip.erp.cartera.analisis.riesgodeterioro.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/cartera/analisis/riesgo-deterioro")
@RequiredArgsConstructor
public class AnalisisRiesgoDeterioroController {

    private static final String PERMISO_VIEW = "CARTERA_ANALISIS_VIEW";
    private final LogEventoService logEventoService;
    private final HttpServletRequest httpRequest;


    private final AnalisisRiesgoDeterioroService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // CORTES
    // =========================================================

    @GetMapping("/cortes")
    public List<LocalDate> listarCortes() {

        validarAcceso();

        return service.listarCortes();
    }

    // =========================================================
    // RESUMEN
    // =========================================================

    @GetMapping("/resumen")
    public RiesgoDeterioroResumenDTO consultarResumen(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito
    ) {

        validarAcceso();

        return auditar("Consultó el resumen del informe Riesgo y Deterioro.", service.consultarResumen(
                fechaCorte,
                idAgencia,
                idLineaCredito
        ));
    }

    // =========================================================
    // EDADES
    // =========================================================

    @GetMapping("/edades")
    public List<RiesgoDeterioroEdadDTO> consultarEdades(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "CONTABLE")
            String tipoEdad,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito
    ) {

        validarAcceso();

        return service.consultarEdades(
                fechaCorte,
                tipoEdad,
                idAgencia,
                idLineaCredito
        );
    }

    // =========================================================
    // SEGMENTACIÓN
    // =========================================================

    @GetMapping("/segmentacion")
    public List<RiesgoDeterioroSegmentoDTO> consultarSegmentacion(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "LINEA")
            String dimension,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito
    ) {

        validarAcceso();

        return service.consultarSegmentacion(
                fechaCorte,
                dimension,
                idAgencia,
                idLineaCredito
        );
    }

    // =========================================================
    // EVOLUCIÓN
    // =========================================================

    @GetMapping("/evolucion")
    public List<RiesgoDeterioroEvolucionDTO> consultarEvolucion(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaDesde,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaHasta,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito
    ) {

        validarAcceso();

        return service.consultarEvolucion(
                fechaDesde,
                fechaHasta,
                idAgencia,
                idLineaCredito
        );
    }

    // =========================================================
    // CONCENTRACIÓN
    // =========================================================

    @GetMapping("/concentracion")
    public List<RiesgoDeterioroConcentracionDTO> consultarConcentracion(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "PERDIDA_ESPERADA")
            String criterio,

            @RequestParam(defaultValue = "20")
            Integer limite,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito
    ) {

        validarAcceso();

        return service.consultarConcentracion(
                fechaCorte,
                criterio,
                limite,
                idAgencia,
                idLineaCredito
        );
    }

    // =========================================================
    // DETALLE
    // =========================================================

    @GetMapping("/detalle")
    public List<RiesgoDeterioroDetalleDTO> consultarDetalle(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito
    ) {

        validarAcceso();

        return auditar("Consultó el detalle del informe Riesgo y Deterioro.", service.consultarDetalle(
                fechaCorte,
                idAgencia,
                idLineaCredito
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
        String[][] filtros = {
                {"fechaCorte", "Fecha de corte"},
                {"fechaDesde", "Fecha desde"},
                {"fechaHasta", "Fecha hasta"},
                {"idAgencia", "Agencia (ID)"},
                {"idLineaCredito", "Línea de crédito (ID)"},
                {"tipoEdad", "Tipo de edad"},
                {"dimension", "Dimensión"},
                {"criterio", "Criterio"},
                {"limite", "Límite"}
        };
        for (String[] filtro : filtros) {
            String valor = httpRequest.getParameter(filtro[0]);
            if (valor != null && !valor.isBlank()) {
                detalle.append(" ").append(filtro[1]).append(": ")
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
                "CONSULTAR RIESGO Y DETERIORO",
                detalle.toString(),
                httpRequest
        );
        return resultado;
    }
}