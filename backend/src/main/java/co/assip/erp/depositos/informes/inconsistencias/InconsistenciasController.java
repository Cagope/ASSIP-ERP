package co.assip.erp.depositos.informes.inconsistencias;

import co.assip.erp.depositos.informes.inconsistencias.dto.InconsistenciasRequest;
import co.assip.erp.depositos.informes.inconsistencias.dto.InconsistenciaSaldoDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/depositos/informes/inconsistencias")
public class InconsistenciasController {

    private static final String PERMISO_VIEW = "DEPOSITOS_INFORMES_VIEW";

    private final InconsistenciasService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    public InconsistenciasController(
            InconsistenciasService service,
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
    public List<InconsistenciaSaldoDTO> consultar(
            @RequestBody InconsistenciasRequest request,
            HttpServletRequest httpRequest
    ) {
        validarAcceso();

        List<InconsistenciaSaldoDTO> resultado = service.consultar(request);
        String accion = "CONSULTAR INCONSISTENCIAS DE SALDOS";
        String descripcion = accion
                + ": fecha de corte=" + request.getFechaCorte()
                + "; agencia=" + codigoAgencia(request.getAgencia())
                + "; inconsistencias devueltas=" + resultado.size() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                accion,
                descripcion,
                httpRequest
        );

        return resultado;
    }

    private String codigoAgencia(String idAgencia) {
        if (idAgencia == null || idAgencia.isBlank() || "0".equals(idAgencia.trim())) {
            return "TODAS";
        }

        return jdbcTemplate.query(
                "SELECT LPAD(TRIM(CAST(codigo_agencia AS TEXT)), 2, '0') "
                        + "FROM general.datos_agencias WHERE id_agencia = ?",
                rs -> rs.next() ? rs.getString(1) : "NO ENCONTRADA",
                Integer.parseInt(idAgencia.trim())
        );
    }

    private void validarAcceso() {
        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuarioActual, PERMISO_VIEW);
    }
}
