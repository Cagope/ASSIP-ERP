package co.assip.erp.cdat.analisis.concentracion;

import co.assip.erp.cdat.analisis.concentracion.dto.ConcentracionCdatDepositanteDTO;
import co.assip.erp.cdat.analisis.concentracion.dto.ConcentracionCdatDetalleDTO;
import co.assip.erp.cdat.analisis.concentracion.dto.ConcentracionCdatResumenDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/cdat/analisis/concentracion")
@RequiredArgsConstructor
public class ConcentracionCdatController {

    private static final String PERMISO =
            "CDAT_ANALISIS_VIEW";

    private final ConcentracionCdatService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbc;

    // =========================================================
    // CORTES DISPONIBLES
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
    public ConcentracionCdatResumenDTO consultarResumen(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "false") boolean actual,
            @RequestParam(required = false)
            Integer idAgencia,
            HttpServletRequest request
    ) {

        validarAcceso();

        ConcentracionCdatResumenDTO resultado = service.consultarResumen(
                fechaCorte,
                idAgencia,
                actual
        );

        String descripcion = "CONSULTAR CONCENTRACION CDAT: modalidad=" + (actual ? "A LA FECHA" : "POR CORTE") + "; fecha corte=" + resultado.getFechaCorte()
                + "; agencia=" + codigoAgencia(idAgencia)
                + "; CDAT=" + resultado.getTotalCdats()
                + "; depositantes=" + resultado.getTotalDepositantes()
                + "; saldo total=" + resultado.getSaldoTotal()
                + "; participación top 10=" + resultado.getParticipacionTop10()
                + "; participación top 20=" + resultado.getParticipacionTop20()
                + "; HHI=" + resultado.getHhi() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "CONSULTAR CONCENTRACION CDAT",
                descripcion,
                request
        );

        return resultado;
    }

    // =========================================================
    // RANKING DE DEPOSITANTES
    // =========================================================

    @GetMapping("/ranking")
    public List<ConcentracionCdatDepositanteDTO> consultarRanking(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "false") boolean actual,
            @RequestParam(required = false)
            Integer idAgencia
    ) {

        validarAcceso();

        return service.consultarRanking(
                fechaCorte,
                idAgencia,
                actual
        );
    }

    // =========================================================
    // DETALLE DE CDAT POR DEPOSITANTE
    // =========================================================

    @GetMapping("/depositantes/{idDatosPersonal}/detalle")
    public List<ConcentracionCdatDetalleDTO> consultarDetalle(
            @PathVariable Long idDatosPersonal,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "false") boolean actual,
            @RequestParam(required = false)
            Integer idAgencia,
            HttpServletRequest request
    ) {

        validarAcceso();

        List<ConcentracionCdatDetalleDTO> detalle = service.consultarDetalle(
                fechaCorte,
                idDatosPersonal,
                idAgencia,
                actual
        );

        // No incluir identificadores internos del asociado en el log.
        String descripcion = "CONSULTAR DETALLE CONCENTRACION CDAT: fecha corte="
                + (actual ? LocalDate.now(java.time.ZoneId.of("America/Bogota")) : fechaCorte)
                + "; modalidad=" + (actual ? "A LA FECHA" : "POR CORTE")
                + "; agencia=" + codigoAgencia(idAgencia)
                + "; CDAT consultados=" + detalle.size() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "CONSULTAR DETALLE CONCENTRACION CDAT",
                descripcion,
                request
        );

        return detalle;
    }

    // Auditoría de exportación: el frontend deberá invocar esta operación
    // después de generar el archivo, usando los filtros de la consulta.
    @PostMapping("/exportacion")
    public void registrarExportacion(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte,
            @RequestParam(defaultValue = "false") boolean actual,
            @RequestParam(required = false) Integer idAgencia,
            HttpServletRequest request
    ) {
        validarAcceso();
        ConcentracionCdatResumenDTO resumen = service.consultarResumen(fechaCorte, idAgencia, actual);
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "EXPORTAR CONCENTRACION CDAT",
                "Excel | Modalidad=" + (actual ? "A LA FECHA" : "POR CORTE") + " | Corte=" + resumen.getFechaCorte()
                        + " | Agencia=" + codigoAgencia(idAgencia)
                        + " | Depositantes=" + resumen.getTotalDepositantes(),
                request
        );
    }

    private String codigoAgencia(Integer idAgencia) {

        if (idAgencia == null) {
            return "TODAS LAS AUTORIZADAS";
        }

        return jdbc.queryForObject(
                "SELECT TRIM(codigo_agencia) FROM general.datos_agencias WHERE id_agencia = ?",
                String.class,
                idAgencia
        );
    }

    private void validarAcceso() {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO
        );
    }
}