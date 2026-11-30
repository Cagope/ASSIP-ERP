package co.assip.erp.depositos.informes.saldos_menores;

import co.assip.erp.depositos.informes.saldos_menores.dto.SaldosMenoresRequestDTO;
import co.assip.erp.depositos.informes.saldos_menores.dto.SaldosMenoresResponseDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/informes/saldos-menores")
@RequiredArgsConstructor
public class SaldosMenoresController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final SaldosMenoresService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public SaldosMenoresResponseDTO consultar(
            @RequestBody SaldosMenoresRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        SaldosMenoresResponseDTO respuesta = service.consultar(request);

        int cantidad = respuesta.getItems() == null ? 0 : respuesta.getItems().size();
        String accion = "CONSULTAR SALDOS MENORES";
        String descripcion = accion
                + ": fecha de corte=" + request.getFechaCorte()
                + "; agencia=" + codigoAgencia(request.getIdAgencia())
                + "; forma de ahorro=" + codigoForma(request.getCodigoForma())
                + "; valor máximo=" + request.getValorMaximo()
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
            return "TODAS";
        }

        return jdbcTemplate.query(
                "SELECT TRIM(CAST(codigo_agencia AS TEXT)) "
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