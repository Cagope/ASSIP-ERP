package co.assip.erp.depositos.informes.intereses_retencion;

import co.assip.erp.depositos.informes.intereses_retencion.dto.InteresesRetencionRequestDTO;
import co.assip.erp.depositos.informes.intereses_retencion.dto.InteresesRetencionResponseDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/depositos/informes/intereses-retencion")
@RequiredArgsConstructor
public class InteresesRetencionController {

    private static final String PERMISO_VIEW = "DEPOSITOS_INFORMES_VIEW";

    private final InteresesRetencionService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public InteresesRetencionResponseDTO consultar(
            @RequestBody InteresesRetencionRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarAcceso();

        InteresesRetencionResponseDTO respuesta = service.consultar(request);
        int registros = respuesta != null && respuesta.getItems() != null
                ? respuesta.getItems().size()
                : 0;

        String descripcion = String.format(
                "CONSULTAR INTERESES Y RETENCION: período=%s a %s; agencia=%s; "
                        + "forma de ahorro=%s; cuenta=%s; registros devueltos=%d.",
                request.getFechaInicial(),
                request.getFechaFinal(),
                codigoAgencia(request.getIdAgencia()),
                todasSiVacio(request.getCodigoForma()),
                todasSiVacio(request.getCodigoCuenta()),
                registros
        );

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                "CONSULTAR INTERESES Y RETENCION",
                descripcion,
                httpRequest
        );

        return respuesta;
    }

    private String codigoAgencia(Integer idAgencia) {
        if (idAgencia == null || idAgencia == 0) {
            return "TODAS";
        }

        String codigo = jdbcTemplate.queryForObject(
                "SELECT TRIM(CAST(codigo_agencia AS TEXT)) "
                        + "FROM general.datos_agencias WHERE id_agencia = ?",
                String.class,
                idAgencia
        );
        return codigo == null || codigo.isBlank() ? "SIN CODIGO" : codigo;
    }

    private String todasSiVacio(String valor) {
        return valor == null || valor.isBlank() || "0".equals(valor.trim())
                ? "TODAS"
                : valor.trim();
    }

    private void validarAcceso() {
        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuarioActual, PERMISO_VIEW);
    }
}
