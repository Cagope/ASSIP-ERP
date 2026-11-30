package co.assip.erp.general.zona;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.ArrayList;
import java.util.Objects;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/general/zonas")
public class ZonaController {

    private final ZonaService service;

    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;

    public ZonaController(ZonaService service, LogEventoService logEventoService,
                          UsuarioSesionService usuarioSesionService) {
        this.service = service;
        this.logEventoService = logEventoService;
        this.usuarioSesionService = usuarioSesionService;
    }

    @GetMapping
    public ResponseEntity<List<Zona>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Zona> obtenerPorId(@PathVariable Integer id) {
        return ResponseEntity.ok(service.obtenerPorId(id));
    }

    @PostMapping
    public ResponseEntity<Zona> guardar(@RequestBody Zona zona, HttpServletRequest request) {
        Zona creada = service.guardar(zona);
        auditar("CREAR ZONA", detalle(creada), request);
        return ResponseEntity.ok(creada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Zona> actualizar(@PathVariable Integer id, @RequestBody Zona zona, HttpServletRequest request) {
        Zona anterior = service.obtenerPorId(id);
        String identidad = detalle(anterior);
        List<String> cambios = new ArrayList<>();
        cambio(cambios, "Codigo", anterior.getCodigoZona(), zona.getCodigoZona());
        cambio(cambios, "Nombre", anterior.getNombreZona(), zona.getNombreZona());
        cambio(cambios, "Comentario", anterior.getComentarioZona(), zona.getComentarioZona());
        Zona actualizada = service.actualizar(id, zona);
        auditar("MODIFICAR ZONA", identidad + " | Actual=" + actualizada.getCodigoZona()
                + " - " + actualizada.getNombreZona() + " | Campos modificados="
                + (cambios.isEmpty() ? "NINGUNO" : String.join(", ", cambios)), request);
        return ResponseEntity.ok(actualizada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id, HttpServletRequest request) {
        String identidad = detalle(service.obtenerPorId(id));
        service.eliminar(id);
        auditar("ELIMINAR ZONA", identidad, request);
        return ResponseEntity.noContent().build();
    }

    // Acciones explícitas del listado; las cargas auxiliares no generan eventos funcionales.
    @PostMapping("/auditoria-listado")
    public void auditarListado(@RequestBody AuditoriaListado datos, HttpServletRequest request) {
        String accion = switch (datos.operacion()) {
            case "CONSULTA" -> "CONSULTAR ZONAS";
            case "EXCEL" -> "EXPORTAR ZONAS";
            case "IMPRESION" -> "SOLICITAR IMPRESION ZONAS";
            default -> throw new IllegalArgumentException("Operacion no valida");
        };
        if (datos.registros() < 0) {
            throw new IllegalArgumentException("Cantidad de registros no valida");
        }
        auditar(accion, "Codigo=" + filtro(datos.codigo()) + " | Nombre=" + filtro(datos.nombre())
                + " | Registros=" + datos.registros()
                + ("CONSULTA".equals(datos.operacion()) ? "" : " | Formato=" + datos.operacion()), request);
    }

    public record AuditoriaListado(String operacion, String codigo, String nombre, int registros) {}

    private String filtro(String valor) {
        return valor == null || valor.isBlank() ? "TODOS" : valor.trim();
    }

    private String detalle(Zona zona) {
        return "Zona=" + zona.getCodigoZona() + " - " + zona.getNombreZona();
    }

    private void cambio(List<String> cambios, String campo, Object anterior, Object nuevo) {
        if (!Objects.equals(anterior, nuevo)) {
            cambios.add(campo);
        }
    }

    private void auditar(String accion, String descripcion, HttpServletRequest request) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "GENERAL", accion, descripcion, request);
    }
}
