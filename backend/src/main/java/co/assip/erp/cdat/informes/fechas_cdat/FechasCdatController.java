package co.assip.erp.cdat.informes.fechas_cdat;

import co.assip.erp.cdat.informes.fechas_cdat.dto.FechasCdatRequestDTO;
import co.assip.erp.cdat.informes.fechas_cdat.dto.FechasCdatResponseDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cdat/informes/fechas")
@RequiredArgsConstructor
public class FechasCdatController {

    private static final String PERMISO =
            "CDAT_INFORMES_VIEW";

    private final FechasCdatService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @PostMapping("/consultar")
    public FechasCdatResponseDTO consultar(
            @RequestBody FechasCdatRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        FechasCdatResponseDTO respuesta = service.consultar(request);

        String descripcion = "CONSULTAR FECHAS CDAT: tipo informe="
                + valor(request.getTipoInforme())
                + "; fecha inicial=" + request.getFechaInicial()
                + "; fecha final=" + request.getFechaFinal()
                + "; CDAT=" + (respuesta.getResumen() != null
                        ? respuesta.getResumen().getCantidad() : 0)
                + "; valor total=" + (respuesta.getResumen() != null
                        ? respuesta.getResumen().getValorTotal() : 0)
                + "; tasa promedio=" + (respuesta.getResumen() != null
                        ? respuesta.getResumen().getPromedioTasa() : 0)
                + "; plazo promedio=" + (respuesta.getResumen() != null
                        ? respuesta.getResumen().getPromedioPlazo() : 0)
                + "; resultados=" + (respuesta.getResultados() != null
                        ? respuesta.getResultados().size() : 0) + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "CONSULTAR FECHAS CDAT",
                descripcion,
                httpRequest
        );

        return respuesta;
    }

    private String valor(String texto) {
        return texto == null || texto.isBlank() ? "TODOS" : texto.trim();
    }

    private void validarAcceso() {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO
        );
    }
}