package co.assip.erp.depositos.informes.movimientos_por_meses;

import co.assip.erp.depositos.informes.movimientos_por_meses.dto.MovimientosPorMesesRequestDTO;
import co.assip.erp.depositos.informes.movimientos_por_meses.dto.MovimientosPorMesesResponseDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/informes/movimientos-por-meses")
@RequiredArgsConstructor
public class MovimientosPorMesesController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final MovimientosPorMesesService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public MovimientosPorMesesResponseDTO consultar(
            @RequestBody MovimientosPorMesesRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        MovimientosPorMesesResponseDTO resultado = service.consultar(request);

        String agencia = obtenerCodigoAgencia(request.getIdAgencia());
        String forma = request.getCodigoForma() == null
                || request.getCodigoForma().isBlank()
                || "0".equals(request.getCodigoForma().trim())
                ? "TODAS"
                : request.getCodigoForma().trim();

        String descripcion = "Consultó movimientos por meses: fecha de corte="
                + request.getFechaCorte()
                + "; agencia=" + agencia
                + "; forma de ahorro=" + forma
                + "; meses solicitados=" + request.getMeses()
                + "; tipo de informe=" + request.getTipoInforme()
                + "; meses devueltos=" + (resultado.getMeses() == null
                        ? 0 : resultado.getMeses().size())
                + "; movimientos=" + resultado.getTotalMovimientos() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                "CONSULTAR MOVIMIENTOS POR MESES",
                descripcion,
                httpRequest
        );

        return resultado;
    }

    private String obtenerCodigoAgencia(Integer idAgencia) {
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