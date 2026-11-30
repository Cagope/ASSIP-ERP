package co.assip.erp.general.subzona;

import co.assip.erp.general.zona.Zona;
import co.assip.erp.general.zona.ZonaRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.ArrayList;
import java.util.Objects;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/general/sub-zonas")
public class SubZonaController {

    private final SubZonaService service;
    private final ZonaRepository zonaRepository;

    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;

    public SubZonaController(SubZonaService service, ZonaRepository zonaRepository, LogEventoService logEventoService,
                          UsuarioSesionService usuarioSesionService) {
        this.service = service;
        this.zonaRepository = zonaRepository;
        this.logEventoService = logEventoService;
        this.usuarioSesionService = usuarioSesionService;
    }

    @GetMapping
    public ResponseEntity<List<SubZona>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubZona> obtenerPorId(@PathVariable Integer id) {
        return ResponseEntity.ok(service.obtenerPorId(id));
    }

    @PostMapping
    public ResponseEntity<SubZona> guardar(@RequestBody SubZona zona, HttpServletRequest request) {
        SubZona creada = service.guardar(zona);
        auditar("CREAR SUBZONA", detalle(creada), request);
        return ResponseEntity.ok(creada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SubZona> actualizar(@PathVariable Integer id, @RequestBody SubZona zona, HttpServletRequest request) {
        SubZona anterior = service.obtenerPorId(id);
        String identidad = detalle(anterior);
        List<String> cambios = new ArrayList<>();
        cambio(cambios, "Codigo", anterior.getCodigoSubZona(), zona.getCodigoSubZona());
        cambio(cambios, "Nombre", anterior.getNombreSubZona(), zona.getNombreSubZona());
        cambio(cambios, "Comentario", anterior.getComentarioSubZona(), zona.getComentarioSubZona());
        if (zona.getZona() != null) {
            cambio(cambios, "Zona", anterior.getZona().getIdZona(), zona.getZona().getIdZona());
        }
        SubZona actualizada = service.actualizar(id, zona);
        auditar("MODIFICAR SUBZONA", identidad + " | Actual=" + detalle(actualizada) + " | Campos modificados="
                + (cambios.isEmpty() ? "NINGUNO" : String.join(", ", cambios)), request);
        return ResponseEntity.ok(actualizada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id, HttpServletRequest request) {
        String identidad = detalle(service.obtenerPorId(id));
        service.eliminar(id);
        auditar("ELIMINAR SUBZONA", identidad, request);
        return ResponseEntity.noContent().build();
    }

    // Acciones explícitas del listado; las cargas auxiliares no generan eventos funcionales.
    @PostMapping("/auditoria-listado")
    public void auditarListado(@RequestBody AuditoriaListado datos, HttpServletRequest request) {
        String accion = switch (datos.operacion()) {
            case "CONSULTA" -> "CONSULTAR SUBZONAS";
            case "EXCEL" -> "EXPORTAR SUBZONAS";
            case "IMPRESION" -> "SOLICITAR IMPRESION SUBZONAS";
            default -> throw new IllegalArgumentException("Operacion no valida");
        };
        if (datos.registros() < 0) {
            throw new IllegalArgumentException("Cantidad de registros no valida");
        }
        auditar(accion, "Codigo=" + filtro(datos.codigo()) + " | Nombre=" + filtro(datos.nombre())
                + " | Zona=" + filtro(datos.zona()) + " | Registros=" + datos.registros()
                + ("CONSULTA".equals(datos.operacion()) ? "" : " | Formato=" + datos.operacion()), request);
    }

    public record AuditoriaListado(String operacion, String codigo, String nombre, String zona, int registros) {}

    private String filtro(String valor) {
        return valor == null || valor.isBlank() ? "TODOS" : valor.trim();
    }

    private String detalle(SubZona zona) {
        Zona padre = zonaRepository.findById(zona.getZona().getIdZona()).orElseThrow();
        return "Subzona=" + zona.getCodigoSubZona() + " - " + zona.getNombreSubZona()
                + " | Zona=" + padre.getCodigoZona() + " - " + padre.getNombreZona();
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
