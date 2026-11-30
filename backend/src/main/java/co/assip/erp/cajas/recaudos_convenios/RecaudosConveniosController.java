package co.assip.erp.cajas.recaudos_convenios;

import co.assip.erp.cajas.recaudos_convenios.dto.RecaudoConvenioConvenioDTO;
import co.assip.erp.cajas.recaudos_convenios.dto.RecaudoConvenioDTO;
import co.assip.erp.cajas.recaudos_convenios.dto.RecaudoConvenioRequestDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/cajas/recaudos_convenios")
@RequiredArgsConstructor
public class RecaudosConveniosController {

    private final RecaudosConveniosService service;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;

    @GetMapping("/convenios-activos")
    public List<RecaudoConvenioConvenioDTO> listarConveniosActivos(
            @RequestParam Integer idAgencia
    ) {
        return service.listarConveniosActivos(idAgencia);
    }

    @GetMapping
    public List<RecaudoConvenioDTO> listarPorProvision(
            @RequestParam Long idProvision
    ) {
        return service.listarPorProvision(idProvision);
    }

    @PostMapping("/aplicar")
    public RecaudoConvenioDTO aplicar(
            @RequestBody RecaudoConvenioRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        RecaudoConvenioDTO resultado = service.aplicar(request);

        String descripcion = "APLICAR RECAUDO CONVENIO: "
                + "recaudo=" + resultado.getIdRecaudoConvenio()
                + "; agencia=" + String.format("%02d", resultado.getIdAgencia())
                + "; caja=" + resultado.getIdCaja()
                + "; convenio=" + resultado.getCodigoConvenio()
                + " - " + resultado.getNombreConvenio()
                + "; factura=" + resultado.getNumeroFactura()
                + "; RC=" + resultado.getNumeroComprobante()
                + "; valor=" + resultado.getValorRecaudo()
                + "; estado=" + resultado.getEstadoRecaudo() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CAJAS",
                "APLICAR RECAUDO CONVENIO",
                descripcion,
                httpRequest
        );
        return resultado;
    }
}