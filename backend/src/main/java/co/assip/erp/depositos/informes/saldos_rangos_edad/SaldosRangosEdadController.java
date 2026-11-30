package co.assip.erp.depositos.informes.saldos_rangos_edad;

import co.assip.erp.depositos.informes.saldos_rangos_edad.dto.SaldosRangosEdadRequestDTO;
import co.assip.erp.depositos.informes.saldos_rangos_edad.dto.SaldosRangosEdadResponseDTO;
import co.assip.erp.depositos.informes.saldos_rangos_edad.dto.SaldosRangosEdadRangoDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.stream.Collectors;

@RestController
@RequestMapping("/depositos/informes/saldos-rangos-edad")
@RequiredArgsConstructor
public class SaldosRangosEdadController {

    private static final String PERMISO_VIEW = "DEPOSITOS_INFORMES_VIEW";

    private final SaldosRangosEdadService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public SaldosRangosEdadResponseDTO consultar(
            @RequestBody SaldosRangosEdadRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        validarAcceso();

        SaldosRangosEdadResponseDTO respuesta = service.consultar(request);
        int cantidad = respuesta.getItemsExcel() == null ? 0 : respuesta.getItemsExcel().size();

        String intervalos = request.getRangos() == null ? "SIN RANGOS"
                : request.getRangos().stream()
                .map(r -> String.valueOf(r.getNombreRango()) + "[" + r.getEdadInicial() + "-" + r.getEdadFinal() + "]")
                .collect(Collectors.joining(", "));

        String accion = "CONSULTAR SALDOS POR RANGOS DE EDAD";
        String descripcion = accion
                + ": fecha de corte=" + request.getFechaCorte()
                + "; agencia=" + codigoAgencia(request.getIdAgencia())
                + "; rangos=" + intervalos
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
                "SELECT LPAD(TRIM(CAST(codigo_agencia AS TEXT)), 2, '0') "
                        + "FROM general.datos_agencias WHERE id_agencia = ?",
                rs -> rs.next() ? rs.getString(1) : "NO ENCONTRADA",
                idAgencia
        );
    }

    private void validarAcceso() {
        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuarioActual, PERMISO_VIEW);
    }
}
