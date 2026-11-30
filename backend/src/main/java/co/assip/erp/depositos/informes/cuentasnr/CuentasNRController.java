package co.assip.erp.depositos.informes.cuentasnr;

import co.assip.erp.depositos.informes.cuentasnr.dto.CuentasNRRequestDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.List;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/informes/cuentas-nr")
public class CuentasNRController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final CuentasNRService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    public CuentasNRController(
            CuentasNRService service,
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

    @PostMapping
    public Object resolver(
            @RequestBody CuentasNRRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        Object resultado = service.resolver(request);

        // No se auditan tipos de informe no reconocidos como consultas exitosas.
        String tipo = request.getTipoInforme() == null
                ? "" : request.getTipoInforme().trim().toUpperCase();

        if ("NUEVAS".equals(tipo) || "RETIRADAS".equals(tipo)) {
            int cantidad = resultado instanceof List<?> lista ? lista.size() : 0;
            String accion = "NUEVAS".equals(tipo)
                    ? "CONSULTAR CUENTAS NUEVAS"
                    : "CONSULTAR CUENTAS RETIRADAS";

            String descripcion = accion
                    + ": período=" + request.getFechaInicial()
                    + " a " + request.getFechaFinal()
                    + "; agencia=" + codigoAgencia(request.getIdAgencia())
                    + "; forma de ahorro=" + forma(request.getForma())
                    + "; cuentas devueltas=" + cantidad + ".";

            logEventoService.registrarEvento(
                    usuarioSesionService.idUsuario(),
                    "DEPOSITOS",
                    accion,
                    descripcion,
                    httpRequest
            );
        }

        return resultado;
    }

    private String codigoAgencia(Integer idAgencia) {
        if (idAgencia == null || idAgencia == 0) {
            return "TODAS";
        }
        return jdbcTemplate.query(
                "SELECT TRIM(CAST(codigo_agencia AS TEXT)) "
                        + "FROM general.datos_agencias WHERE id_agencia = ?",
                rs -> rs.next() ? rs.getString(1) : "NO ENCONTRADA",
                idAgencia
        );
    }

    private String forma(String codigoForma) {
        return codigoForma == null || codigoForma.isBlank()
                || "0".equals(codigoForma.trim())
                ? "TODAS" : codigoForma.trim();
    }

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
}