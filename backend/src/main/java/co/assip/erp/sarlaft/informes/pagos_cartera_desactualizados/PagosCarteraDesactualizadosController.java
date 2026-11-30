package co.assip.erp.sarlaft.informes.pagos_cartera_desactualizados;

import co.assip.erp.sarlaft.informes.pagos_cartera_desactualizados.dto.InformePagosCarteraDesactualizadosDTO;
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
@RequestMapping("/sarlaft/informes/pagos-cartera-desactualizados")
public class PagosCarteraDesactualizadosController {
    private final PagosCarteraDesactualizadosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public PagosCarteraDesactualizadosController(PagosCarteraDesactualizadosService service,
            UsuarioSesionService usuarioSesionService, AccessValidator accessValidator,
            LogEventoService logEventoService) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
    }

    public record Filtros(LocalDate fechaInicial, LocalDate fechaFinal, Integer idAgencia) {}

    @PostMapping
    public List<InformePagosCarteraDesactualizadosDTO> consultar(@RequestBody Filtros filtros, HttpServletRequest request) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
        var resultados = service.consultar(filtros.fechaInicial(), filtros.fechaFinal(), filtros.idAgencia());
        BigDecimal total = resultados.stream().map(InformePagosCarteraDesactualizadosDTO::valorPago)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "SARLAFT",
                "CONSULTAR PAGOS DE CARTERA CON DATOS DESACTUALIZADOS",
                "Fecha inicial=" + filtros.fechaInicial() + " | Fecha final=" + filtros.fechaFinal()
                + " | Registros=" + resultados.size() + " | Valor total pagos=" + total.toPlainString(), request);
        return resultados;
    }
}
