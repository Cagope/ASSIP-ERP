package co.assip.erp.depositos.informes.asociados_sin_movimientos;

import co.assip.erp.depositos.informes.asociados_sin_movimientos.dto.AsociadosSinMovimientosRequestDTO;
import co.assip.erp.depositos.informes.asociados_sin_movimientos.dto.AsociadosSinMovimientosResponseDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/informes/asociados_sin_movimientos")
@RequiredArgsConstructor
public class AsociadosSinMovimientosController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final AsociadosSinMovimientosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public AsociadosSinMovimientosResponseDTO consultar(
            @RequestBody AsociadosSinMovimientosRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        AsociadosSinMovimientosResponseDTO resultado = service.consultar(request);

        String descripcion = "CONSULTAR ASOCIADOS SIN MOVIMIENTOS: fecha de corte="
                + request.getFechaCorte()
                + "; agencia=" + codigoAgencia(request.getIdAgencia())
                + "; forma de ahorro=" + forma(request.getCodigoForma())
                + "; días mínimos=" + request.getDiasMinimos()
                + "; tipo de saldo=" + tipoSaldo(request.getTipoSaldo())
                + "; saldo mínimo=" + request.getSaldoMinimo()
                + "; cuentas devueltas="
                + (resultado.getItems() == null ? 0 : resultado.getItems().size())
                + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                "CONSULTAR ASOCIADOS SIN MOVIMIENTOS",
                descripcion,
                httpRequest
        );

        return resultado;
    }

    // Los filtros del log utilizan códigos de negocio, no identificadores internos.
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

    private String tipoSaldo(Integer tipoSaldo) {
        if (tipoSaldo == null || tipoSaldo == 0) return "TODOS";
        if (tipoSaldo == 1) return "CON SALDO";
        if (tipoSaldo == 2) return "SIN SALDO";
        return "DESCONOCIDO";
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