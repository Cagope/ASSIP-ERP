package co.assip.erp.depositos.informes.antiguedad_asociados;

import co.assip.erp.depositos.informes.antiguedad_asociados.dto.AntiguedadAsociadosRequestDTO;
import co.assip.erp.depositos.informes.antiguedad_asociados.dto.AntiguedadAsociadosResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/informes/antiguedad-asociados")
@RequiredArgsConstructor
public class AntiguedadAsociadosController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final AntiguedadAsociadosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public AntiguedadAsociadosResponseDTO consultar(
            @RequestBody AntiguedadAsociadosRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        List<Integer> agencias = SecurityUtils.getAgencias();
        Integer agencia = request.getIdAgencia();
        if (agencias.isEmpty() || agencia == null
                || (agencia != 0 && !agencias.contains(agencia))) {
            throw new SecurityException("Agencia no autorizada.");
        }

        List<Integer> alcance = agencia == 0 ? agencias : List.of(agencia);
        AntiguedadAsociadosResponseDTO resultado = service.consultar(request, alcance);

        int cuentas = resultado.getItemsExcel() == null
                ? 0 : resultado.getItemsExcel().size();

        String descripcion = "CONSULTAR ANTIGUEDAD DE ASOCIADOS"
                + ": fecha de corte=" + request.getFechaCorte()
                + "; agencia=" + codigoAgencia(request.getIdAgencia())
                + "; límite pantalla=" + request.getLimitePantalla()
                + "; registros Excel=" + cuentas + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                "CONSULTAR ANTIGUEDAD DE ASOCIADOS",
                descripcion,
                httpRequest
        );

        return resultado;
    }

    private String codigoAgencia(Integer idAgencia) {
        if (idAgencia == null || idAgencia == 0) {
            return "TODAS LAS AUTORIZADAS";
        }
        return jdbcTemplate.query(
                "SELECT TRIM(CAST(codigo_agencia AS TEXT)) "
                        + "FROM general.datos_agencias WHERE id_agencia = ?",
                rs -> rs.next() ? rs.getString(1) : "NO ENCONTRADA",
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
                PERMISO_VIEW
        );
    }
}