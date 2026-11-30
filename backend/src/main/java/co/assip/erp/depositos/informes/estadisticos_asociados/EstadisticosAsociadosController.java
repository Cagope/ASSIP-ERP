package co.assip.erp.depositos.informes.estadisticos_asociados;

import co.assip.erp.depositos.informes.estadisticos_asociados.dto.EstadisticosAsociadosRequestDTO;
import co.assip.erp.depositos.informes.estadisticos_asociados.dto.EstadisticosAsociadosResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/informes/estadisticos-asociados")
@RequiredArgsConstructor
public class EstadisticosAsociadosController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final EstadisticosAsociadosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public EstadisticosAsociadosResponseDTO consultar(
            @RequestBody EstadisticosAsociadosRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        EstadisticosAsociadosResponseDTO respuesta = service.consultar(request);

        int cantidadDetalle = respuesta.getDetalle() == null
                ? 0 : respuesta.getDetalle().size();
        int cantidadCategorias = respuesta.getItems() == null
                ? 0 : respuesta.getItems().size();
        String accion = "CONSULTAR ESTADISTICOS DE ASOCIADOS";
        String descripcion = accion
                + ": fecha de corte=" + request.getFechaCorte()
                + "; agencia=" + codigoAgencia(request.getIdAgencia())
                + "; forma de ahorro=" + codigoForma(request.getCodigoForma())
                + "; categorias devueltas=" + cantidadCategorias
                + "; registros detalle=" + cantidadDetalle + ".";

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

    private String codigoForma(String codigoForma) {
        if (codigoForma == null || codigoForma.isBlank()
                || "0".equals(codigoForma.trim())) {
            return "TODAS";
        }
        return codigoForma.trim();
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