package co.assip.erp.cartera.analisis.concentracioncartera;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;


import co.assip.erp.cartera.analisis.concentracioncartera.dto.ConcentracionCarteraControlDTO;
import co.assip.erp.cartera.analisis.concentracioncartera.dto.ConcentracionCarteraResumenDTO;
import co.assip.erp.cartera.analisis.concentracioncartera.dto.ConcentracionDetalleCreditoDTO;
import co.assip.erp.cartera.analisis.concentracioncartera.dto.ConcentracionDetalleDeudorDTO;
import co.assip.erp.cartera.analisis.concentracioncartera.dto.ConcentracionRankingDeudorDTO;
import co.assip.erp.cartera.analisis.concentracioncartera.dto.ConcentracionSegmentoDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/cartera/analisis/concentracion-cartera")
@RequiredArgsConstructor
public class ConcentracionCarteraController {

    private static final String PERMISO_VIEW = "CARTERA_ANALISIS_VIEW";
    private final LogEventoService logEventoService;
    private final HttpServletRequest httpRequest;


    private final ConcentracionCarteraService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // CONTROL
    // =========================================================

    @GetMapping("/control")
    public ConcentracionCarteraControlDTO control() {

        validarAcceso();

        return service.control();
    }

    // =========================================================
    // CORTES
    // =========================================================

    @GetMapping("/cortes")
    public List<LocalDate> cortes() {

        validarAcceso();

        return service.cortes();
    }

    // =========================================================
    // RESUMEN
    // =========================================================

    @GetMapping("/resumen")
    public ConcentracionCarteraResumenDTO resumen(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String codigoGarantia,

            @RequestParam(required = false)
            String codigoClasificacion,

            @RequestParam(required = false)
            String edadContable,

            @RequestParam(required = false)
            String codigoDestino
    ) {

        validarAcceso();

        return auditar("Consultó el resumen del informe Concentración de Cartera.", service.resumen(
                fechaCorte,
                idAgencia,
                idLineaCredito,
                codigoGarantia,
                codigoClasificacion,
                edadContable,
                codigoDestino
        ));
    }

    // =========================================================
    // DEUDORES POR EXPOSICIÓN
    // =========================================================

    @GetMapping("/deudores-exposicion")
    public List<ConcentracionRankingDeudorDTO> deudoresExposicion(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "50")
            Integer limite,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String codigoGarantia,

            @RequestParam(required = false)
            String codigoClasificacion,

            @RequestParam(required = false)
            String edadContable,

            @RequestParam(required = false)
            String codigoDestino
    ) {

        validarAcceso();

        return auditar("Consultó la sección deudores por exposición del informe Concentración de Cartera.", service.deudoresExposicion(
                fechaCorte,
                limite,
                idAgencia,
                idLineaCredito,
                codigoGarantia,
                codigoClasificacion,
                edadContable,
                codigoDestino
        ));
    }

    // =========================================================
    // DEUDORES POR DETERIORO
    // =========================================================

    @GetMapping("/deudores-deterioro")
    public List<ConcentracionRankingDeudorDTO> deudoresDeterioro(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "50")
            Integer limite,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String codigoGarantia,

            @RequestParam(required = false)
            String codigoClasificacion,

            @RequestParam(required = false)
            String edadContable,

            @RequestParam(required = false)
            String codigoDestino
    ) {

        validarAcceso();

        return auditar("Consultó la sección deudores por deterioro del informe Concentración de Cartera.", service.deudoresDeterioro(
                fechaCorte,
                limite,
                idAgencia,
                idLineaCredito,
                codigoGarantia,
                codigoClasificacion,
                edadContable,
                codigoDestino
        ));
    }

    // =========================================================
    // LÍNEAS
    // =========================================================

    @GetMapping("/lineas")
    public List<ConcentracionSegmentoDTO> lineas(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String codigoGarantia,

            @RequestParam(required = false)
            String codigoClasificacion,

            @RequestParam(required = false)
            String edadContable,

            @RequestParam(required = false)
            String codigoDestino
    ) {

        validarAcceso();

        return auditar("Consultó el análisis por líneas de crédito del informe Concentración de Cartera.", service.lineas(
                fechaCorte,
                idAgencia,
                idLineaCredito,
                codigoGarantia,
                codigoClasificacion,
                edadContable,
                codigoDestino
        ));
    }

    // =========================================================
    // AGENCIAS
    // =========================================================

    @GetMapping("/agencias")
    public List<ConcentracionSegmentoDTO> agencias(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String codigoGarantia,

            @RequestParam(required = false)
            String codigoClasificacion,

            @RequestParam(required = false)
            String edadContable,

            @RequestParam(required = false)
            String codigoDestino
    ) {

        validarAcceso();

        return auditar("Consultó el análisis por agencias del informe Concentración de Cartera.", service.agencias(
                fechaCorte,
                idAgencia,
                idLineaCredito,
                codigoGarantia,
                codigoClasificacion,
                edadContable,
                codigoDestino
        ));
    }

    // =========================================================
    // GARANTÍAS
    // =========================================================

    @GetMapping("/garantias")
    public List<ConcentracionSegmentoDTO> garantias(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String codigoGarantia,

            @RequestParam(required = false)
            String codigoClasificacion,

            @RequestParam(required = false)
            String edadContable,

            @RequestParam(required = false)
            String codigoDestino
    ) {

        validarAcceso();

        return auditar("Consultó la sección Garantías del informe Concentración de Cartera.", service.garantias(
                fechaCorte,
                idAgencia,
                idLineaCredito,
                codigoGarantia,
                codigoClasificacion,
                edadContable,
                codigoDestino
        ));
    }

    // =========================================================
    // CLASIFICACIONES
    // =========================================================

    @GetMapping("/clasificaciones")
    public List<ConcentracionSegmentoDTO> clasificaciones(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String codigoGarantia,

            @RequestParam(required = false)
            String codigoClasificacion,

            @RequestParam(required = false)
            String edadContable,

            @RequestParam(required = false)
            String codigoDestino
    ) {

        validarAcceso();

        return auditar("Consultó la sección Clasificaciones del informe Concentración de Cartera.", service.clasificaciones(
                fechaCorte,
                idAgencia,
                idLineaCredito,
                codigoGarantia,
                codigoClasificacion,
                edadContable,
                codigoDestino
        ));
    }

    // =========================================================
    // EDADES CONTABLES
    // =========================================================

    @GetMapping("/edades-contables")
    public List<ConcentracionSegmentoDTO> edadesContables(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String codigoGarantia,

            @RequestParam(required = false)
            String codigoClasificacion,

            @RequestParam(required = false)
            String edadContable,

            @RequestParam(required = false)
            String codigoDestino
    ) {

        validarAcceso();

        return auditar("Consultó la sección Edades Contables del informe Concentración de Cartera.", service.edadesContables(
                fechaCorte,
                idAgencia,
                idLineaCredito,
                codigoGarantia,
                codigoClasificacion,
                edadContable,
                codigoDestino
        ));
    }

    // =========================================================
    // DESTINOS
    // =========================================================

    @GetMapping("/destinos")
    public List<ConcentracionSegmentoDTO> destinos(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String codigoGarantia,

            @RequestParam(required = false)
            String codigoClasificacion,

            @RequestParam(required = false)
            String edadContable,

            @RequestParam(required = false)
            String codigoDestino
    ) {

        validarAcceso();

        return auditar("Consultó la sección Destinos del informe Concentración de Cartera.", service.destinos(
                fechaCorte,
                idAgencia,
                idLineaCredito,
                codigoGarantia,
                codigoClasificacion,
                edadContable,
                codigoDestino
        ));
    }

    // =========================================================
    // DETALLE DEUDORES
    // =========================================================

    @GetMapping("/detalle-deudores")
    public List<ConcentracionDetalleDeudorDTO> detalleDeudores(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String codigoGarantia,

            @RequestParam(required = false)
            String codigoClasificacion,

            @RequestParam(required = false)
            String edadContable,

            @RequestParam(required = false)
            String codigoDestino
    ) {

        validarAcceso();

        return auditar("Consultó el detalle de deudores del informe Concentración de Cartera.", service.detalleDeudores(
                fechaCorte,
                idAgencia,
                idLineaCredito,
                codigoGarantia,
                codigoClasificacion,
                edadContable,
                codigoDestino
        ));
    }

    // =========================================================
    // DETALLE CRÉDITOS
    // =========================================================

    @GetMapping("/detalle-creditos")
    public List<ConcentracionDetalleCreditoDTO> detalleCreditos(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(required = false)
            Long idDatosPersonal,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer idLineaCredito,

            @RequestParam(required = false)
            String codigoGarantia,

            @RequestParam(required = false)
            String codigoClasificacion,

            @RequestParam(required = false)
            String edadContable,

            @RequestParam(required = false)
            String codigoDestino
    ) {

        validarAcceso();

        return auditar("Consultó el detalle de créditos del informe Concentración de Cartera.", service.detalleCreditos(
                fechaCorte,
                idDatosPersonal,
                idAgencia,
                idLineaCredito,
                codigoGarantia,
                codigoClasificacion,
                edadContable,
                codigoDestino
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
                {"idAgencia", "Agencia (ID)"},
                {"idLineaCredito", "Línea de crédito (ID)"},
                {"codigoGarantia", "Garantía"},
                {"codigoClasificacion", "Clasificación"},
                {"edadContable", "Edad contable"},
                {"codigoDestino", "Destino"},
                {"limite", "Límite de resultados"},
                {"idDatosPersonal", "Persona consultada (ID)"}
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
                "CONSULTAR CONCENTRACION DE CARTERA",
                detalle.toString(),
                httpRequest
        );
        return resultado;
    }
}