package co.assip.erp.cdat.informes.estadisticos_cdat;

import co.assip.erp.cdat.informes.estadisticos_cdat.dto.EstadisticosCdatDetalleDTO;
import co.assip.erp.cdat.informes.estadisticos_cdat.dto.EstadisticosCdatDetalleRequestDTO;
import co.assip.erp.cdat.informes.estadisticos_cdat.dto.EstadisticosCdatRequestDTO;
import co.assip.erp.cdat.informes.estadisticos_cdat.dto.EstadisticosCdatResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/cdat/informes/estadisticos-cdat")
@RequiredArgsConstructor
public class EstadisticosCdatController {

    private static final String PERMISO =
            "CDAT_INFORMES_VIEW";

    private final EstadisticosCdatService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @PostMapping("/consultar")
    public EstadisticosCdatResponseDTO consultar(
            @RequestBody EstadisticosCdatRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        EstadisticosCdatResponseDTO resultado = service.consultar(request);

        String descripcion = "CONSULTAR ESTADISTICOS CDAT: modalidad=" + (request.isActual() ? "A LA FECHA" : "POR CORTE") + "; fecha corte="
                + valorFiltro(request.getFechaCorteActual())
                + "; CDAT=" + (resultado.getResumen() == null ? 0 : resultado.getResumen().getTotalCdats())
                + "; capital captado=" + (resultado.getResumen() == null ? 0 : resultado.getResumen().getValorTotalCaptado())
                + "; tasa promedio=" + (resultado.getResumen() == null ? 0 : resultado.getResumen().getPromedioTasa())
                + "; plazo promedio=" + (resultado.getResumen() == null ? 0 : resultado.getResumen().getPromedioPlazo())
                + "; vencen próximos 30 días=" + (resultado.getResumen() == null ? 0 : resultado.getResumen().getVencen30Dias())
                + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "CONSULTAR ESTADISTICOS CDAT",
                descripcion,
                httpRequest
        );

        return resultado;
    }

    @PostMapping("/detalle")
    public List<EstadisticosCdatDetalleDTO> detalle(
            @RequestBody EstadisticosCdatDetalleRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        List<EstadisticosCdatDetalleDTO> resultado = service.detalle(request);

        String descripcion = "CONSULTAR DETALLE ESTADISTICOS CDAT: modalidad=" + (request.isActual() ? "A LA FECHA" : "POR CORTE") + "; fecha corte="
                + valorFiltro(request.getFechaCorte())
                + "; bloque=" + valorFiltro(request.getTipoBloque())
                + "; concepto=" + valorFiltro(request.getConcepto())
                + "; registros=" + resultado.size() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "CONSULTAR DETALLE ESTADISTICOS CDAT",
                descripcion,
                httpRequest
        );

        return resultado;
    }

    private String valorFiltro(String valor) {
        return valor == null || valor.isBlank() ? "TODOS" : valor.trim();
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