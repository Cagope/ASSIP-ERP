package co.assip.erp.depositos.informes.movimientos_diarios;

import co.assip.erp.depositos.informes.movimientos_diarios.dto.MovimientosDiariosRequestDTO;
import co.assip.erp.depositos.informes.movimientos_diarios.dto.MovimientosDiariosResponseDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/depositos/informes/movimientos-diarios")
@RequiredArgsConstructor
public class MovimientosDiariosController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final MovimientosDiariosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public MovimientosDiariosResponseDTO consultar(
            @RequestBody MovimientosDiariosRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        MovimientosDiariosResponseDTO resultado = service.consultar(request);

        String descripcion = "Consultó movimientos diarios: período="
                + request.getFechaInicial() + " a " + request.getFechaFinal()
                + "; agencia=" + codigoAgencia(request.getIdAgencia())
                + "; forma de ahorro=" + filtro(request.getCodigoForma())
                + "; tipo de movimiento=" + filtro(request.getCodigoMovimiento())
                + "; registros devueltos=" + (resultado.getItems() == null
                    ? 0 : resultado.getItems().size()) + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                "CONSULTAR MOVIMIENTOS DIARIOS",
                descripcion,
                httpRequest
        );

        return resultado;
    }

    @GetMapping("/tipos-movimiento")
    public List<Map<String, Object>> listarTiposMovimiento() {

        validarAcceso();

        String sql = """
                SELECT
                    TRIM(codigo_movimiento) AS codigo_movimiento,
                    descripcion
                FROM depositos.tipo_movimiento
                ORDER BY codigo_movimiento
                """;

        return service.listarTiposMovimiento(sql);
    }

    private String filtro(String valor) {
        return valor == null || valor.isBlank() || "0".equals(valor.trim())
                ? "TODAS" : valor.trim();
    }

    private String codigoAgencia(Integer idAgencia) {
        if (idAgencia == null || idAgencia == 0) {
            return "TODAS";
        }

        return jdbcTemplate.query(
                """
                SELECT TRIM(CAST(codigo_agencia AS TEXT))
                FROM general.datos_agencias
                WHERE id_agencia = ?
                """,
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