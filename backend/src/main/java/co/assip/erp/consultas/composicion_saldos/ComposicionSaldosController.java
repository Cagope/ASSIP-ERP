package co.assip.erp.consultas.composicion_saldos;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/consultas/composicion-saldos")
@RequiredArgsConstructor
public class ComposicionSaldosController {
    private final ComposicionSaldosService service;
    private final ComposicionSaldosExcelService excel;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService sesion;
    private final LogEventoService auditoria;

    public record Filtros(LocalDate corte, Integer idAgencia, TipoComposicion tipo) {}

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "GERENCIA_COMPOSICION_SALDOS_VIEW");
    }

    @GetMapping("/tipos")
    public TipoComposicion[] tipos() {
        validar();
        return TipoComposicion.values();
    }

    @PostMapping("/{producto}/consultar")
    public List<ComposicionSaldosService.Categoria> consultar(
            @PathVariable String producto, @RequestBody Filtros filtros,
            HttpServletRequest http) {
        validar();
        var detalle = service.detalle(filtros.corte(), filtros.idAgencia(), filtros.tipo(), producto);
        var resumen = service.resumir(detalle);
        registrar("CONSULTAR COMPOSICION SALDOS", producto, filtros, detalle.size(), http);
        return resumen;
    }

    @PostMapping("/{producto}/excel")
    public ResponseEntity<byte[]> exportar(@PathVariable String producto,
            @RequestBody Filtros filtros, HttpServletRequest http) throws java.io.IOException {
        validar();
        var detalle = service.detalle(filtros.corte(), filtros.idAgencia(), filtros.tipo(), producto);
        byte[] archivo = excel.generar(service.resumir(detalle), detalle);
        registrar("EXPORTAR COMPOSICION SALDOS EXCEL", producto, filtros, detalle.size(), http);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=composicion_"
                        + producto + "_" + filtros.corte() + ".xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    private void registrar(String accion, String producto, Filtros filtros,
                           int registros, HttpServletRequest http) {
        auditoria.registrarEvento(sesion.idUsuario(), "GERENCIA", accion,
                "Producto=" + producto + " | Corte=" + filtros.corte()
                        + " | Composición=" + filtros.tipo() + " | Registros=" + registros, http);
    }
}
