package co.assip.erp.depositos.informes.estado_aportes_ahorros;

import co.assip.erp.depositos.informes.estado_aportes_ahorros.dto.*;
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
@RequestMapping("/depositos/informes/estado-aportes-ahorros")
public class EstadoAportesAhorrosController {
    private final EstadoAportesAhorrosService service;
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

    private void auditar(String accion, EstadoAportesAhorrosRequestDTO f, EstadoAportesAhorrosResponseDTO r, HttpServletRequest req) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "DEPOSITOS", accion + " ESTADO DE APORTES Y AHORROS",
            "Fecha=" + r.fecha() + "; Estado=" + r.estado() + "; Agencias=" + r.detalle().stream().map(EstadoAportesAhorrosDetalleDTO::codigoAgencia).distinct().toList()
            + "; Zonas=" + r.resumen().zonas() + "; Subzonas=" + r.resumen().subzonas() + "; Asociados=" + r.resumen().asociados() + "; Aportes=" + r.resumen().aportes() + "; Ahorros=" + r.resumen().ahorros(), req);
    }
    @PostMapping("/consultar")
    public EstadoAportesAhorrosResponseDTO consultar(@RequestBody EstadoAportesAhorrosRequestDTO f, HttpServletRequest req) {
        var r = service.consultar(f, agencias()); auditar("CONSULTAR", f, r, req); return r;
    }
    @PostMapping("/exportar")
    public EstadoAportesAhorrosResponseDTO exportar(@RequestBody EstadoAportesAhorrosRequestDTO f, HttpServletRequest req) {
        var r = service.consultar(f, agencias()); auditar("EXPORTAR", f, r, req); return r;
    }
}
