package co.assip.erp.depositos.informes.cumpleanios_asociados;

import co.assip.erp.depositos.informes.cumpleanios_asociados.dto.CumpleaniosAsociadosRequestDTO;
import co.assip.erp.depositos.informes.cumpleanios_asociados.dto.CumpleaniosAsociadosResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/informes/cumpleanios-asociados")
@RequiredArgsConstructor
public class CumpleaniosAsociadosController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final CumpleaniosAsociadosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public CumpleaniosAsociadosResponseDTO consultar(
            @RequestBody CumpleaniosAsociadosRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        CumpleaniosAsociadosResponseDTO respuesta = service.consultar(request);

        int cantidad = respuesta.getItems() == null ? 0 : respuesta.getItems().size();
        String accion = "CONSULTAR CUMPLEANIOS DE ASOCIADOS";
        String descripcion = accion
                + ": fecha inicial=" + request.getFechaInicial()
                + "; fecha final=" + request.getFechaFinal()
                + "; agencia=" + codigoAgencia(request.getIdAgencia())
                + "; asociados devueltos=" + cantidad + ".";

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
            return "TODAS";
        }
        return jdbcTemplate.query(
                "SELECT LPAD(TRIM(CAST(codigo_agencia AS TEXT)), 2, '0') "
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