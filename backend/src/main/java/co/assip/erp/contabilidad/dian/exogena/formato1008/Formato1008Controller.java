package co.assip.erp.contabilidad.dian.formatos.formato1008;

import co.assip.erp.contabilidad.dian.formatos.formato1008.dto.Formato1008RequestDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/contabilidad/dian/formatos/formato1008")
@RequiredArgsConstructor
public class Formato1008Controller {
    private final Formato1008Service service;
    private final Formato1008ExcelService excel;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        validar();
        return service.agencias();
    }

    @GetMapping("/conceptos")
    public List<Map<String, Object>> conceptos(@RequestParam int anoGravable) {
        validar();
        return service.conceptos(anoGravable);
    }

    @PostMapping("/consultar")
    public Map<String, Object> consultar(@RequestBody Formato1008RequestDTO filtro, HttpServletRequest http) {
        validar();
        var r = service.consultar(filtro);
        auditar("CONSULTAR DIAN FORMATO 1008", filtro, r, http);
        return Map.of("agencia", r.agencia(), "filas", r.filas().stream().limit(200).toList(),
                "registros", r.filas().size(), "totales", r.totales(), "alertas", r.alertas().size(),
                "saldosDisponibles", r.saldosDisponibles());
    }

    @PostMapping("/exportar")
    public ResponseEntity<byte[]> exportar(@RequestBody Formato1008RequestDTO filtro,
            @RequestParam(defaultValue = "FORMATO") String modalidad, HttpServletRequest http) throws IOException {
        validar();
        if (!Set.of("FORMATO", "SOPORTE", "INCONSISTENCIAS").contains(modalidad)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Modalidad no válida");
        }
        var r = service.consultar(filtro, modalidad.equals("SOPORTE"));
        if (!r.saldosDisponibles()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No existen saldos disponibles para los filtros seleccionados");
        }
        byte[] archivo = excel.generar(r, modalidad);
        auditar("EXPORTAR DIAN FORMATO 1008 " + modalidad, filtro, r, http);
        String nombre = "DIAN_1008_" + filtro.anoGravable() + "_" + r.agencia().split(" - ", 2)[0]
                + "_" + modalidad + ".xlsx";
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + nombre)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "CONTABILIDAD_VIEW");
    }

    private void auditar(String accion, Formato1008RequestDTO filtro, Formato1008Service.Resultado r,
            HttpServletRequest http) {
        String descripcion = "Agencia=" + r.agencia() + " | Año gravable=" + filtro.anoGravable()
                + " | Concepto=" + Objects.toString(filtro.concepto(), "TODOS")
                + " | Registros=" + r.filas().size() + " | Alertas=" + r.alertas().size()
                + " | Saldos disponibles=" + r.saldosDisponibles()
                + " | Totales=" + r.totales();
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD", accion, descripcion, http);
    }
}
