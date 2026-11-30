package co.assip.erp.depositos.informes.extracto_asociado;

import co.assip.erp.depositos.informes.extracto_asociado.dto.*;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/depositos/informes/extracto_asociado")
@RequiredArgsConstructor
public class ExtractoAsociadoController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final ExtractoAsociadoService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping("/buscar-asociados")
    public List<ExtractoAsociadoBusquedaDTO> buscarAsociados(
            @RequestParam(required = false) String documento,
            @RequestParam(required = false) String nombres,
            @RequestParam(required = false) String primerApellido,
            @RequestParam(required = false) String segundoApellido,
            @RequestParam(required = false) String codigoCuenta
    ) {

        validarAcceso();

        return service.buscarAsociados(
                documento,
                nombres,
                primerApellido,
                segundoApellido,
                codigoCuenta
        );
    }

    @PostMapping
    public ExtractoAsociadoResponseDTO consultar(
            @RequestBody ExtractoAsociadoRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        ExtractoAsociadoResponseDTO resultado = service.consultar(request);

        // Se registra el documento de negocio, nunca el ID interno del asociado.
        String documento = resultado.getResumen() == null
                ? "NO DISPONIBLE"
                : resultado.getResumen().getDocumento();
        int cuentas = resultado.getCuentas() == null
                ? 0
                : resultado.getCuentas().size();
        int movimientos = resultado.getMovimientos() == null
                ? 0
                : resultado.getMovimientos().size();

        String descripcion = "CONSULTAR EXTRACTO ASOCIADO: documento="
                + (documento == null || documento.isBlank() ? "NO DISPONIBLE" : documento.trim())
                + "; período=" + request.getFechaInicial() + " a " + request.getFechaFinal()
                + "; forma de ahorro=" + filtroForma(request.getCodigoForma())
                + "; cuentas devueltas=" + cuentas
                + "; movimientos devueltos=" + movimientos
                + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                "CONSULTAR EXTRACTO ASOCIADO",
                descripcion,
                httpRequest
        );

        return resultado;
    }

    private String filtroForma(String codigoForma) {
        return codigoForma == null || codigoForma.isBlank() || "0".equals(codigoForma.trim())
                ? "TODAS"
                : codigoForma.trim();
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