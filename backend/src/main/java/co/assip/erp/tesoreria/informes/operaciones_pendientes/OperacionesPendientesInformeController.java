package co.assip.erp.tesoreria.informes.operaciones_pendientes;

import co.assip.erp.tesoreria.informes.operaciones_pendientes.dto.*;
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
import java.io.IOException;

@RestController
@RequestMapping("/tesoreria/informes/operaciones-pendientes")
public class OperacionesPendientesInformeController {
    private final OperacionesPendientesInformeService service;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;

    public OperacionesPendientesInformeController(OperacionesPendientesInformeService service,
            UsuarioSesionService sesion, AccessValidator acceso, LogEventoService log) {
        this.service = service;
        this.sesion = sesion;
        this.acceso = acceso;
        this.log = log;
    }

    private List<Integer> autorizadas() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        acceso.validarAcceso(usuario, "TESORERIA_OPERACIONES_PENDIENTES_VIEW");
        var agencias = SecurityUtils.getAgencias();
        if (agencias.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sin agencias autorizadas");
        }
        return agencias;
    }

    @GetMapping("/filtros")
    public Map<String, Object> filtros(@RequestParam(required = false) Integer agencia,
            HttpServletRequest request) {
        var resultado = service.filtros(service.seleccion(agencia, autorizadas()));
        request.setAttribute("ASSIP_AUDITORIA_FUNCIONAL_CONFIRMADA", true);
        return resultado;
    }

    @GetMapping
    public OperacionesPendientesInformeDTO consultar(@ModelAttribute OperacionesPendientesFiltrosDTO f,
            HttpServletRequest request) {
        var agencias = service.seleccion(f.agencia(), autorizadas());
        var resultado = service.consultar(f, agencias);
        auditar(f, agencias, resultado, "CONSULTAR", request);
        return resultado;
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> excel(@ModelAttribute OperacionesPendientesFiltrosDTO f,
            HttpServletRequest request) throws IOException {
        var agencias = service.seleccion(f.agencia(), autorizadas());
        var resultado = service.consultar(f, agencias);
        byte[] archivo = OperacionesPendientesInformeExportador.excel(resultado);
        auditar(f, agencias, resultado, "EXPORTAR EXCEL", request);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=operaciones_pendientes.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    private void auditar(OperacionesPendientesFiltrosDTO f, List<Integer> agencias,
            OperacionesPendientesInformeDTO r, String accion, HttpServletRequest request) {
        log.registrarEvento(sesion.idUsuario(), "TESORERIA", accion + " OPERACIONES PENDIENTES",
                "Agencias=" + service.agencias(agencias).stream().map(a -> a.get("codigoAgencia")).toList()
                + " | Modulo=" + texto(f.modulo()) + " | Proceso=" + texto(f.proceso())
                + " | Naturaleza=" + texto(f.naturaleza()) + " | Estado=" + texto(f.estado())
                + " | Antiguedad=" + texto(f.antiguedad()) + " | Tercero=" + texto(f.tercero())
                + " | Funcionario=" + texto(f.funcionario()) + " | Registros=" + r.resumen().operaciones()
                + " | Entradas=" + r.resumen().entradas() + " | Salidas=" + r.resumen().salidas()
                + " | Pendiente bruto=" + r.resumen().valorPendiente(), request);
    }

    private String texto(String valor) {
        return valor == null || valor.isBlank() ? "TODOS" : valor;
    }
}
