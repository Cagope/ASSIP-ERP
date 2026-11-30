package co.assip.erp.sarlaft.informes.cancelaciones_cdat_desactualizados;

import co.assip.erp.sarlaft.informes.cancelaciones_cdat_desactualizados.dto.InformeCancelacionesCdatDesactualizadosDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sarlaft/informes/cancelaciones-cdat-desactualizados")
public class CancelacionesCdatDesactualizadosController {
    private final CancelacionesCdatDesactualizadosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public CancelacionesCdatDesactualizadosController(CancelacionesCdatDesactualizadosService service,
            UsuarioSesionService usuarioSesionService, AccessValidator accessValidator,
            LogEventoService logEventoService) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
    }

    public record Filtros(LocalDate fechaInicial, LocalDate fechaFinal, Integer idAgencia) {}

    @GetMapping("/agencias")
    public List<InformeCancelacionesCdatDesactualizadosDTO.Agencia> agencias() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
        return service.agencias();
    }

    @PostMapping
    public List<InformeCancelacionesCdatDesactualizadosDTO> consultar(@RequestBody Filtros filtros, HttpServletRequest request) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
        var resultados = service.consultar(filtros.fechaInicial(), filtros.fechaFinal(), filtros.idAgencia());
        BigDecimal total = resultados.stream().map(InformeCancelacionesCdatDesactualizadosDTO::capitalOriginal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        String agencia = filtros.idAgencia() == null || filtros.idAgencia() == 0
                ? "TODAS AUTORIZADAS" : service.agencias().stream()
                .filter(a -> a.id().equals(filtros.idAgencia()))
                .map(InformeCancelacionesCdatDesactualizadosDTO.Agencia::codigo).findFirst().orElse(String.valueOf(filtros.idAgencia()));
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "SARLAFT",
                "CONSULTAR CANCELACIONES DE CDAT CON DATOS DESACTUALIZADOS",
                "Agencia=" + agencia + " | Fecha inicial=" + filtros.fechaInicial() + " | Fecha final=" + filtros.fechaFinal()
                + " | Registros=" + resultados.size() + " | Capital total=" + total.toPlainString(), request);
        return resultados;
    }
}
