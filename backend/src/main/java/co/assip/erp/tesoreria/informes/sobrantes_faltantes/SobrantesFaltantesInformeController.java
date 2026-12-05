package co.assip.erp.tesoreria.informes.sobrantes_faltantes;

import co.assip.erp.tesoreria.informes.sobrantes_faltantes.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.*;
import java.util.*;

@RestController
@RequestMapping("/tesoreria/informes/sobrantes-faltantes")
public class SobrantesFaltantesInformeController {
    private final SobrantesFaltantesInformeService service;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;

    public SobrantesFaltantesInformeController(SobrantesFaltantesInformeService service,
            UsuarioSesionService sesion, AccessValidator acceso, LogEventoService log) {
        this.service = service;
        this.sesion = sesion;
        this.acceso = acceso;
        this.log = log;
    }

    private List<Integer> autorizadas() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        acceso.validarAcceso(usuario, "TESORERIA_MOVIMIENTOS_FONDOS_VIEW");
        var agencias = SecurityUtils.getAgencias();
        if (agencias.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sin agencias autorizadas");
        }
        return agencias;
    }

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias(HttpServletRequest request) {
        var resultado = service.agencias(autorizadas());
        request.setAttribute("ASSIP_AUDITORIA_FUNCIONAL_CONFIRMADA", true);
        return resultado;
    }

    @GetMapping("/cajas")
    public List<Map<String, Object>> cajas(HttpServletRequest request) {
        var resultado = service.cajas(autorizadas());
        request.setAttribute("ASSIP_AUDITORIA_FUNCIONAL_CONFIRMADA", true);
        return resultado;
    }

    @PostMapping("/consultar")
    public InformeDTO consultar(@RequestBody FiltrosDTO f, HttpServletRequest request) {
        var agencias = service.seleccion(f, autorizadas());
        var resultado = service.consultar(f, agencias);
        auditar(f, agencias, resultado, "CONSULTAR", request);
        return resultado;
    }

    @PostMapping("/exportar/{formato}")
    public ResponseEntity<byte[]> exportar(@PathVariable String formato,
            @RequestBody FiltrosDTO f, HttpServletRequest request) throws Exception {
        var agencias = service.seleccion(f, autorizadas());
        var resultado = service.consultar(f, agencias);
        boolean excel = "excel".equals(formato);
        if (!excel && !"pdf".equals(formato)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato no válido");
        }
        byte[] archivo = excel ? SobrantesFaltantesExportador.excel(resultado, f)
                : SobrantesFaltantesExportador.pdf(resultado, f);
        auditar(f, agencias, resultado, "EXPORTAR " + formato.toUpperCase(Locale.ROOT), request);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=sobrantes_faltantes."
                        + (excel ? "xlsx" : "pdf"))
                .contentType(MediaType.parseMediaType(excel
                        ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        : "application/pdf"))
                .body(archivo);
    }

    private void auditar(FiltrosDTO f, List<Integer> agencias, InformeDTO r,
            String accion, HttpServletRequest request) {
        String caja = f.caja() == null || f.caja() == 0 ? "TODAS" : service.cajas(agencias).stream()
                .filter(c -> ((Number) c.get("idCaja")).longValue() == f.caja())
                .map(c -> c.get("codigoCaja") + " - " + c.get("nombreCaja"))
                .findFirst().orElse("NO IDENTIFICADA");
        log.registrarEvento(sesion.idUsuario(), "TESORERIA", accion + " SOBRANTES Y FALTANTES",
                "Agencias=" + service.agencias(agencias).stream().map(a -> a.get("codigoAgencia")).toList()
                + " | Caja=" + caja + " | Cajero=" + (f.cajero() == null || f.cajero().isBlank() ? "TODOS" : f.cajero())
                + " | Tipo=" + (f.tipo() == null ? "TODOS" : f.tipo())
                + " | Desde=" + f.fechaInicial() + " | Hasta=" + f.fechaFinal()
                + " | Registros=" + r.filas().size() + " | Sobrantes=" + r.sobrantes()
                + " | Faltantes=" + r.faltantes(), request);
    }
}
