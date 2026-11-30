package co.assip.erp.general.agencia;

import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Objects;
import java.util.ArrayList;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Controlador REST para gestión de Agencias
 * Endpoint base: /api/v1/general/agencias
 */
@RestController
@RequestMapping("/general/agencias")
public class AgenciaController {

    private final AgenciaService service;

    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;

    public AgenciaController(AgenciaService service, LogEventoService logEventoService,
                             UsuarioSesionService usuarioSesionService) {
        this.service = service;
        this.logEventoService = logEventoService;
        this.usuarioSesionService = usuarioSesionService;
    }

    @GetMapping
    public List<Agencia> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public Agencia obtenerPorId(@PathVariable Integer id) {
        return service.obtenerPorId(id);
    }

    @PostMapping
    public Agencia crear(@RequestBody Agencia agencia, HttpServletRequest request) {
        Agencia creada = service.guardar(agencia);
        auditar("CREAR AGENCIA", detalle(creada), request);
        return creada;
    }

    @PutMapping("/{id}")
    public Agencia actualizar(@PathVariable Integer id, @RequestBody Agencia agencia,
                              HttpServletRequest request) {
        Agencia anterior = service.obtenerPorId(id);
        String identidad = detalle(anterior);
        List<String> cambios = new ArrayList<>();
        cambio(cambios, "Codigo", anterior.getCodigoAgencia(), agencia.getCodigoAgencia());
        cambio(cambios, "Nombre", anterior.getNombreAgencia(), agencia.getNombreAgencia());
        cambio(cambios, "Sigla", anterior.getSiglaAgencia(), agencia.getSiglaAgencia());
        cambio(cambios, "Direccion", anterior.getDireccionAgencia(), agencia.getDireccionAgencia());
        cambio(cambios, "Correo", anterior.getCorreoAgencia(), agencia.getCorreoAgencia());
        cambio(cambios, "Celular", anterior.getCelularAgencia(), agencia.getCelularAgencia());
        cambio(cambios, "Telefono", anterior.getTelefonoAgencia(), agencia.getTelefonoAgencia());
        cambio(cambios, "Departamento", anterior.getIdDepartamento(), agencia.getIdDepartamento());
        cambio(cambios, "Ciudad", anterior.getIdCiudad(), agencia.getIdCiudad());
        Agencia actualizada = service.actualizar(id, agencia);
        auditar("MODIFICAR AGENCIA", identidad + " | Actual=" + detalle(actualizada)
                + " | Campos modificados=" + (cambios.isEmpty() ? "NINGUNO" : String.join(", ", cambios)), request);
        return actualizada;
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Integer id, HttpServletRequest request) {
        String identidad = detalle(service.obtenerPorId(id));
        service.eliminar(id);
        auditar("ELIMINAR AGENCIA", identidad, request);
    }

    // Acciones explícitas del listado; las cargas auxiliares no generan eventos funcionales.
    @PostMapping("/auditoria-listado")
    public void auditarListado(@RequestBody AuditoriaListado datos, HttpServletRequest request) {
        String accion = switch (datos.operacion()) {
            case "CONSULTA" -> "CONSULTAR AGENCIAS";
            case "EXCEL" -> "EXPORTAR AGENCIAS";
            case "IMPRESION" -> "SOLICITAR IMPRESION AGENCIAS";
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

    private String detalle(Agencia agencia) {
        return "Agencia=" + agencia.getCodigoAgencia() + " - " + agencia.getNombreAgencia();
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
