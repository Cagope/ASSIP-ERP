package co.assip.erp.depositos.informes.resumen_tipo_movimiento;

import co.assip.erp.depositos.informes.resumen_tipo_movimiento.dto.ResumenTipoMovimientoRequestDTO;
import co.assip.erp.depositos.informes.resumen_tipo_movimiento.dto.ResumenTipoMovimientoResponseDTO;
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
@RequestMapping("/depositos/informes/resumen-tipo-movimiento")
@RequiredArgsConstructor
public class ResumenTipoMovimientoController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final ResumenTipoMovimientoService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public ResumenTipoMovimientoResponseDTO consultar(
            @RequestBody ResumenTipoMovimientoRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        ResumenTipoMovimientoResponseDTO resultado = service.consultar(request);
        registrarConsulta("CONSULTAR RESUMEN TIPO MOVIMIENTO", request, resultado, httpRequest);
        return resultado;
    }

    @PostMapping("/detalle")
    public ResumenTipoMovimientoResponseDTO detalle(
            @RequestBody ResumenTipoMovimientoRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        ResumenTipoMovimientoResponseDTO resultado = service.detalle(request);
        registrarConsulta("CONSULTAR DETALLE TIPO MOVIMIENTO", request, resultado, httpRequest);
        return resultado;
    }

    @GetMapping("/tipos-movimiento")
    public List<Map<String, Object>> listarTiposMovimiento() {

        validarAcceso();

        return service.listarTiposMovimiento();
    }

    // Auditoría funcional: no modifica la consulta ni los cálculos del informe.
    private void registrarConsulta(
            String accion,
            ResumenTipoMovimientoRequestDTO request,
            ResumenTipoMovimientoResponseDTO resultado,
            HttpServletRequest httpRequest
    ) {
        String descripcion = accion
                + ": período=" + request.getFechaInicial() + " a " + request.getFechaFinal()
                + "; agencia=" + codigoAgencia(request.getIdAgencia())
                + "; forma de ahorro=" + filtro(request.getCodigoForma())
                + "; tipo de movimiento=" + filtro(request.getCodigoMovimiento())
                + "; registros devueltos=" + (resultado.getItems() == null ? 0 : resultado.getItems().size())
                + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                accion,
                descripcion,
                httpRequest
        );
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
                "SELECT TRIM(CAST(codigo_agencia AS TEXT)) FROM general.datos_agencias WHERE id_agencia = ?",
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