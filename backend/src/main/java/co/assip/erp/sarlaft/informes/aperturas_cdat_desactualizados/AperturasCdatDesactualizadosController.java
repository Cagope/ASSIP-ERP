package co.assip.erp.sarlaft.informes.aperturas_cdat_desactualizados;

import co.assip.erp.sarlaft.informes.aperturas_cdat_desactualizados.dto.InformeAperturasCdatDesactualizadosDTO;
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
@RequestMapping("/sarlaft/informes/aperturas-cdat-desactualizados")
public class AperturasCdatDesactualizadosController {
    private final AperturasCdatDesactualizadosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public AperturasCdatDesactualizadosController(AperturasCdatDesactualizadosService service,
            UsuarioSesionService usuarioSesionService, AccessValidator accessValidator,
            LogEventoService logEventoService) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
    }

    public record Filtros(LocalDate fechaInicial, LocalDate fechaFinal, Integer idAgencia) {}

    @GetMapping("/agencias")
    public List<InformeAperturasCdatDesactualizadosDTO.Agencia> agencias() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
        return service.agencias();
    }

    @PostMapping
    public List<InformeAperturasCdatDesactualizadosDTO> consultar(@RequestBody Filtros filtros, HttpServletRequest request) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
        var resultados = service.consultar(filtros.fechaInicial(), filtros.fechaFinal(), filtros.idAgencia());
        BigDecimal total = resultados.stream().map(InformeAperturasCdatDesactualizadosDTO::valorApertura)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        String agencia = filtros.idAgencia() == null || filtros.idAgencia() == 0
                ? "TODAS AUTORIZADAS" : service.agencias().stream()
                .filter(a -> a.id().equals(filtros.idAgencia()))
                .map(InformeAperturasCdatDesactualizadosDTO.Agencia::codigo).findFirst().orElse(String.valueOf(filtros.idAgencia()));
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "SARLAFT",
                "CONSULTAR APERTURAS DE CDAT CON DATOS DESACTUALIZADOS",
                "Agencia=" + agencia + " | Fecha inicial=" + filtros.fechaInicial() + " | Fecha final=" + filtros.fechaFinal()
                + " | Registros=" + resultados.size() + " | Capital total=" + total.toPlainString(), request);
        return resultados;
    }
}
