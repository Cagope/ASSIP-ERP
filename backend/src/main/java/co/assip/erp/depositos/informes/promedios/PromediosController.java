package co.assip.erp.depositos.informes.promedios;

import co.assip.erp.depositos.informes.promedios.dto.PromediosRequestDTO;
import co.assip.erp.depositos.informes.promedios.dto.PromediosResponseDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.util.List;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/informes/promedios")
@RequiredArgsConstructor
public class PromediosController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final PromediosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public PromediosResponseDTO consultar(
            @RequestBody PromediosRequestDTO request,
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
        PromediosResponseDTO respuesta = service.consultar(request, alcance);

        int cantidad = respuesta.getItemsExcel() == null
                ? 0 : respuesta.getItemsExcel().size();

        String accion = "CONSULTAR PROMEDIOS";
        String descripcion = accion
                + ": fecha de corte=" + request.getFechaCorte()
                + "; agencia=" + codigoAgencia(request.getIdAgencia())
                + "; forma de ahorro=" + codigoForma(request.getCodigoForma())
                + "; límite pantalla=" + request.getLimitePantalla()
                + "; cuentas devueltas=" + cantidad + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                accion,
                descripcion,
                httpRequest
        );

        return respuesta;
    }

    private String codigoAgencia(Integer idAgencia) {
        if (idAgencia == null || idAgencia == 0) {
            return "TODAS LAS AUTORIZADAS";
        }

        return jdbcTemplate.query(
                "SELECT LPAD(TRIM(CAST(codigo_agencia AS TEXT)), 2, '0') "
                        + "FROM general.datos_agencias WHERE id_agencia = ?",
                rs -> rs.next() ? rs.getString(1) : "NO ENCONTRADA",
                idAgencia
        );
    }

    private String codigoForma(String codigoForma) {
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