package co.assip.erp.depositos.informes.rangos;

import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.depositos.informes.rangos.dto.RangosFiltroDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 🎯 RangosController
 * ------------------------------------------------------------
 * Endpoint único para generar informes estadísticos de cuentas
 * por rangos:
 *
 * - EDAD
 * - SALDO
 * - ANTIGUEDAD
 */
@RestController
@RequestMapping("/depositos/informes/rangos")
public class RangosController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final RangosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    public RangosController(
            RangosService service,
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
    public List<RangosItemDTO> consultar(
            @RequestBody RangosRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarAcceso();

        // El servicio valida el tipo y los cuatro intervalos antes de registrar éxito.
        List<RangosItemDTO> resultado = service.consultar(request);
        String tipo = request.getTipo().trim().toUpperCase(java.util.Locale.ROOT);
        String accion = "CONSULTAR RANGOS " + tipo;

        String descripcion = accion
                + ": fecha de corte=" + request.getFechaCorte()
                + "; agencia=" + codigoAgencia(request.getIdAgencia())
                + "; forma de ahorro=" + forma(request.getCodigoForma())
                + "; intervalos=" + intervalos(request.getRangos())
                + "; cuentas devueltas=" + resultado.size() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                accion,
                descripcion,
                httpRequest
        );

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

    private String intervalos(List<RangosFiltroDTO> rangos) {
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < rangos.size(); i++) {
            if (i > 0) {
                texto.append(", ");
            }
            RangosFiltroDTO rango = rangos.get(i);
            texto.append(i + 1)
                    .append("[")
                    .append(rango.getDesde())
                    .append("-")
                    .append(rango.getHasta())
                    .append("]");
        }
        return texto.toString();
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