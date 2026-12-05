package co.assip.erp.cdat.analisis.tasascondiciones;

import co.assip.erp.cdat.analisis.tasascondiciones.dto.AnalisisTasasCdatCondicionDTO;
import co.assip.erp.cdat.analisis.tasascondiciones.dto.AnalisisTasasCdatCorteDTO;
import co.assip.erp.cdat.analisis.tasascondiciones.dto.AnalisisTasasCdatDetalleDTO;
import co.assip.erp.cdat.analisis.tasascondiciones.dto.AnalisisTasasCdatRangoSaldoDTO;
import co.assip.erp.cdat.analisis.tasascondiciones.dto.AnalisisTasasCdatResumenDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/cdat/analisis/tasas-condiciones")
public class AnalisisTasasCdatController {

    private static final String PERMISO =
            "CDAT_ANALISIS_VIEW";

    private final AnalisisTasasCdatService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    public AnalisisTasasCdatController(
            AnalisisTasasCdatService service,
            UsuarioSesionService usuarioSesionService,
            AccessValidator accessValidator,
            LogEventoService logEventoService,
            JdbcTemplate jdbcTemplate
    ) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
        this.jdbcTemplate = jdbcTemplate;
    }

    // =========================================================
    // CORTES DISPONIBLES
    // =========================================================

    @GetMapping("/cortes")
    public ResponseEntity<List<AnalisisTasasCdatCorteDTO>> listarCortes() {

        validarAcceso();

        return ResponseEntity.ok(
                service.listarCortes()
        );
    }

    // =========================================================
    // RESUMEN
    // =========================================================

    @GetMapping("/resumen")
    public ResponseEntity<AnalisisTasasCdatResumenDTO> obtenerResumen(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "false")
            boolean actual,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer plazoMeses,

            @RequestParam(required = false)
            String amortizacion,

            @RequestParam(required = false)
            String rangoSaldo,

            @RequestParam(defaultValue = "false")
            boolean auditarConsulta,

            HttpServletRequest request
    ) {
        validarAcceso();

        AnalisisTasasCdatResumenDTO resultado = service.obtenerResumen(
                fechaCorte,
                actual,
                idAgencia,
                plazoMeses,
                amortizacion,
                rangoSaldo
        );

        if (auditarConsulta) {
            String descripcion = "Modalidad=" + (actual ? "A LA FECHA" : "POR CORTE")
                    + "; fecha=" + (actual ? LocalDate.now(java.time.ZoneId.of("America/Bogota")) : fechaCorte)
                    + "; agencia=" + (idAgencia == null || idAgencia == 0 ? "TODAS LAS AUTORIZADAS" : codigoAgencia(idAgencia))
                    + "; plazo meses=" + (plazoMeses == null || plazoMeses == 0 ? "TODOS" : plazoMeses)
                    + "; amortización=" + (amortizacion == null || amortizacion.isBlank() ? "TODAS" : amortizacion)
                    + "; rango saldo=" + (rangoSaldo == null || rangoSaldo.isBlank() ? "TODOS" : rangoSaldo)
                    + "; CDAT=" + resultado.getCantidadCdats()
                    + "; depositantes=" + resultado.getCantidadDepositantes()
                    + "; saldo total=" + resultado.getSaldoTotal()
                    + "; saldo promedio=" + resultado.getSaldoPromedio()
                    + "; tasa nominal ponderada=" + resultado.getTasaNominalPonderada()
                    + "; tasa efectiva ponderada=" + resultado.getTasaEfectivaPonderada()
                    + "; plazo ponderado meses=" + resultado.getPlazoPonderadoMeses() + ".";

            logEventoService.registrarEvento(
                    usuarioSesionService.idUsuario(),
                    "CDAT",
                    "CONSULTAR TASAS Y CONDICIONES CDAT",
                    descripcion,
                    request
            );
        }

        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // CONDICIONES DE CAPTACIÓN
    // =========================================================

    @GetMapping("/condiciones")
    public ResponseEntity<List<AnalisisTasasCdatCondicionDTO>> obtenerCondiciones(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "false")
            boolean actual,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer plazoMeses,

            @RequestParam(required = false)
            String amortizacion,

            @RequestParam(required = false)
            String rangoSaldo
    ) {

        validarAcceso();

        return ResponseEntity.ok(
                service.obtenerCondiciones(
                        fechaCorte,
                        actual,
                        idAgencia,
                        plazoMeses,
                        amortizacion,
                        rangoSaldo
                )
        );
    }

    // =========================================================
    // RANGOS DE SALDO
    // =========================================================

    @GetMapping("/rangos-saldo")
    public ResponseEntity<List<AnalisisTasasCdatRangoSaldoDTO>> obtenerRangosSaldo(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "false")
            boolean actual,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer plazoMeses,

            @RequestParam(required = false)
            String amortizacion,

            @RequestParam(required = false)
            String rangoSaldo
    ) {

        validarAcceso();

        return ResponseEntity.ok(
                service.obtenerRangosSaldo(
                        fechaCorte,
                        actual,
                        idAgencia,
                        plazoMeses,
                        amortizacion,
                        rangoSaldo
                )
        );
    }

    // =========================================================
    // DETALLE AUDITABLE
    // =========================================================

    @GetMapping("/detalle")
    public ResponseEntity<List<AnalisisTasasCdatDetalleDTO>> obtenerDetalle(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,

            @RequestParam(defaultValue = "false")
            boolean actual,

            @RequestParam(required = false)
            Integer idAgencia,

            @RequestParam(required = false)
            Integer plazoMeses,

            @RequestParam(required = false)
            String amortizacion,

            @RequestParam(required = false)
            String rangoSaldo
    ) {

        validarAcceso();

        return ResponseEntity.ok(
                service.obtenerDetalle(
                        fechaCorte,
                        actual,
                        idAgencia,
                        plazoMeses,
                        amortizacion,
                        rangoSaldo
                )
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
    private String codigoAgencia(Integer idAgencia) {
        return jdbcTemplate.query(
                "SELECT codigo_agencia FROM general.datos_agencias WHERE id_agencia = ?",
                rs -> rs.next() ? rs.getString(1).trim() : "NO DISPONIBLE",
                idAgencia
        );
    }

}