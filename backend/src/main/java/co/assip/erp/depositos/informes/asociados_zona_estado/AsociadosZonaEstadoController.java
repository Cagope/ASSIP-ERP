package co.assip.erp.depositos.informes.asociados_zona_estado;

import co.assip.erp.depositos.informes.asociados_zona_estado.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.*;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/depositos/informes/asociados-zona-estado")
public class AsociadosZonaEstadoController {
    private final AsociadosZonaEstadoService service;
    private final AsociadosZonaEstadoPdfService pdf;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    private List<Integer> agencias() {
        Usuario u = new Usuario(); u.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(u, "DEPOSITOS_INFORMES_VIEW");
        var ids = SecurityUtils.getAgencias();
        if (ids.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sin agencias autorizadas");
        return ids;
    }
    @GetMapping("/filtros")
    public Map<String,Object> filtros() { return service.filtros(agencias()); }

    private void auditar(String accion, AsociadosZonaEstadoRequestDTO f, AsociadosZonaEstadoResponseDTO r, HttpServletRequest req) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "DEPOSITOS", accion + " ASOCIADOS POR ZONA Y ESTADO",
            "Fecha=" + r.fecha() + "; Estado=" + r.estado() + "; Agencias=" + r.detalle().stream().map(AsociadosZonaEstadoDetalleDTO::codigoAgencia).distinct().toList()
            + "; Zonas=" + r.resumen().zonas() + "; Subzonas=" + r.resumen().subzonas() + "; Asociados=" + r.resumen().asociados() + "; Aportes=" + r.resumen().aportes(), req);
    }
    @PostMapping("/consultar")
    public AsociadosZonaEstadoResponseDTO consultar(@RequestBody AsociadosZonaEstadoRequestDTO f, HttpServletRequest req) {
        var r = service.consultar(f, agencias()); auditar("CONSULTAR", f, r, req); return r;
    }
    @PostMapping("/exportar")
    public AsociadosZonaEstadoResponseDTO exportar(@RequestBody AsociadosZonaEstadoRequestDTO f, HttpServletRequest req) {
        var r = service.consultar(f, agencias()); auditar("EXPORTAR", f, r, req); return r;
    }
    @PostMapping("/imprimir")
    public ResponseEntity<byte[]> imprimir(@RequestBody AsociadosZonaEstadoRequestDTO f, HttpServletRequest req) {
        var r = service.consultar(f, agencias()); byte[] bytes = pdf.generar(r); auditar("IMPRIMIR", f, r, req);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=asociados-zona-estado.pdf").body(bytes);
    }
}
