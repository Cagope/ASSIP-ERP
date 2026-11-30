package co.assip.erp.depositos.informes.extracto_por_valor;

import co.assip.erp.depositos.informes.extracto_por_valor.dto.ExtractoPorValorRequestDTO;
import co.assip.erp.depositos.informes.extracto_por_valor.dto.ExtractoPorValorResponseDTO;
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
@RequestMapping("/depositos/informes/extracto-por-valor")
@RequiredArgsConstructor
public class ExtractoPorValorController {

    private static final String PERMISO_VIEW = "DEPOSITOS_INFORMES_VIEW";

    private final ExtractoPorValorService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public ExtractoPorValorResponseDTO consultar(
            @RequestBody ExtractoPorValorRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarAcceso();

        ExtractoPorValorResponseDTO respuesta = service.consultar(request);
        int cantidad = respuesta != null && respuesta.getItems() != null
                ? respuesta.getItems().size()
                : 0;

        String descripcion = String.format(
                "CONSULTAR EXTRACTO POR VALOR: período=%s a %s; agencia=%s; "
                        + "forma de ahorro=%s; valor=%s; tipo de búsqueda=%s; "
                        + "registros devueltos=%d.",
                request.getFechaInicial(),
                request.getFechaFinal(),
                codigoAgencia(request.getIdAgencia()),
                todasSiVacio(request.getCodigoForma()),
                request.getValor(),
                tipoBusqueda(request.getTipoBusqueda()),
                cantidad
        );

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                "CONSULTAR EXTRACTO POR VALOR",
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
                "SELECT TRIM(codigo_agencia) FROM general.datos_agencias WHERE id_agencia = ?",
                String.class,
                idAgencia
        );
        return codigo == null || codigo.isBlank() ? "SIN CODIGO" : codigo;
    }

    private String todasSiVacio(String codigo) {
        return codigo == null || codigo.isBlank() || "0".equals(codigo.trim())
                ? "TODAS"
                : codigo.trim();
    }

    private String tipoBusqueda(String tipo) {
        if (tipo == null) {
            return "AMBOS";
        }
        return switch (tipo.trim().toUpperCase()) {
            case "D" -> "DEBITOS";
            case "C" -> "CREDITOS";
            case "A" -> "AMBOS";
            default -> tipo;
        };
    }

    private void validarAcceso() {
        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuarioActual, PERMISO_VIEW);
    }
}
