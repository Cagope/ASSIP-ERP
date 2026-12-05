package co.assip.erp.tesoreria.informes.limites_efectivo;

import co.assip.erp.tesoreria.informes.limites_efectivo.dto.*;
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
@RequestMapping("/tesoreria/informes/limites-efectivo")
public class LimitesEfectivoController {
    private final LimitesEfectivoService service;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;

    public LimitesEfectivoController(LimitesEfectivoService service,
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

    @GetMapping
    public LimitesEfectivoInformeDTO consultar(@ModelAttribute LimitesEfectivoFiltrosDTO filtros,
            HttpServletRequest request) {
        var f = service.normalizar(filtros);
        var agencias = service.seleccion(f, autorizadas());
        var resultado = service.consultar(f, agencias);
        auditar(f, agencias, resultado, "CONSULTAR", request);
        return resultado;
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> excel(@ModelAttribute LimitesEfectivoFiltrosDTO filtros,
            HttpServletRequest request) throws Exception {
        var f = service.normalizar(filtros);
        var agencias = service.seleccion(f, autorizadas());
        var resultado = service.consultar(f, agencias);
        byte[] archivo = LimitesEfectivoExportador.excel(resultado, f);
        auditar(f, agencias, resultado, "EXPORTAR EXCEL", request);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=limites_efectivo.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    private void auditar(LimitesEfectivoFiltrosDTO f, List<Integer> agencias,
            LimitesEfectivoInformeDTO r, String accion, HttpServletRequest request) {
        log.registrarEvento(sesion.idUsuario(), "TESORERIA", accion + " CONTROL LIMITES EFECTIVO",
                "Agencias=" + service.agencias(agencias).stream().map(a -> a.get("codigoAgencia")).toList()
                + " | Modalidad=" + f.modalidad() + " | Fecha=" + ("FECHA".equals(f.modalidad()) ? f.fecha() : "ULTIMA PROVISION")
                + " | Tipo=" + f.tipoCaja() + " | Estado=" + f.estado()
                + " | Registros=" + r.filas().size() + " | Excesos=" + r.resumen().get("excesos")
                + " | Deficits=" + r.resumen().get("deficits"), request);
    }
}
