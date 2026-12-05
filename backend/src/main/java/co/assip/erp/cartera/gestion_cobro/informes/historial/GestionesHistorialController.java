package co.assip.erp.cartera.gestion_cobro.informes.historial;

import java.util.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.cartera.gestion_cobro.informes.historial.dto.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/gestion-cobro/informes/historial")
public class GestionesHistorialController {
    private static final String PERMISO = "CARTERA_GESTION_COBRO_INFORMES_VIEW";
    private final GestionesHistorialRepository repository;
    private final GestionesHistorialService service;
    private final GestionesHistorialExcel excel;
    private final GestionesHistorialPdf pdf;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService auditoria;

    private Usuario usuario() {
        var u = new Usuario();
        u.setIdUsuario(sesion.idUsuario());
        return u;
    }

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        accessValidator.validarAcceso(usuario(), PERMISO);
        boolean admin = sesion.tieneAccesoTotal();
        var asignadas = sesion.agencias();
        return repository.agencias().stream()
                .filter(a -> !"00".equals(Objects.toString(a.get("codigo_agencia"), "").trim()))
                .filter(a -> admin || asignadas.contains(id(a)))
                .toList();
    }

    private Integer id(Map<String, Object> a) {
        return ((Number) a.get("id_agencia")).intValue();
    }

    private record Alcance(String nombre, List<Integer> ids) {}

    // La consulta sin agencia se limita siempre al alcance de la sesión.
    private Alcance alcance(Integer idAgencia) {
        var permitidas = agencias();
        if (permitidas.isEmpty()) {
            throw new SecurityException("No tiene agencias autorizadas en la sesión.");
        }
        if (idAgencia == null) {
            return new Alcance("TODAS LAS AUTORIZADAS", permitidas.stream().map(this::id).toList());
        }
        var a = permitidas.stream().filter(x -> id(x).equals(idAgencia)).findFirst()
                .orElseThrow(() -> new SecurityException("Agencia no autorizada."));
        return new Alcance(a.get("codigo_agencia") + " - " + a.get("nombre_agencia"), List.of(idAgencia));
    }

    @GetMapping("/filtros")
    public Map<String, List<Map<String, Object>>> filtros(
            @RequestParam(required = false) Integer idAgencia) {
        return repository.filtros(alcance(idAgencia).ids());
    }

    @GetMapping
    public GestionesHistorialResumenDTO consultar(@ModelAttribute GestionesHistorialFiltroDTO f,
                                                     HttpServletRequest request) {
        var a = alcance("CEDULA".equals(f.modalidad()) ? null : f.idAgencia());
        var datos = service.consultar(f, a.ids());
        registrar("CONSULTAR", f.modalidad(), "", descripcion(f, a), datos, request);
        return datos;
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportarExcel(@ModelAttribute GestionesHistorialFiltroDTO f,
                                                HttpServletRequest request) throws Exception {
        return exportar(f, request, true);
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> exportarPdf(@ModelAttribute GestionesHistorialFiltroDTO f,
                                              HttpServletRequest request) throws Exception {
        return exportar(f, request, false);
    }

    private ResponseEntity<byte[]> exportar(GestionesHistorialFiltroDTO f,
                                            HttpServletRequest request, boolean xlsx) throws Exception {
        var a = alcance("CEDULA".equals(f.modalidad()) ? null : f.idAgencia());
        var datos = service.consultar(f, a.ids());
        String descripcion = descripcion(f, a);
        byte[] bytes = xlsx ? excel.generar(datos, descripcion) : pdf.generar(datos, descripcion);
        registrar("EXPORTAR", f.modalidad(), xlsx ? " EXCEL" : " PDF", descripcion, datos, request);
        String nombre = "Historial-cobro-" + f.modalidad() + "-" + f.valor().trim() + (xlsx ? ".xlsx" : ".pdf");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .contentType(MediaType.parseMediaType(xlsx
                        ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" : "application/pdf"))
                .body(bytes);
    }

    private String descripcion(GestionesHistorialFiltroDTO f, Alcance a) {
        var filtros = repository.filtros(a.ids());
        return "Modalidad=" + f.modalidad() + " | Número=" + f.valor() + " | Agencia=" + a.nombre() + " | Desde=" + f.desde() + " | Hasta=" + f.hasta()
                + " | Gestión=" + etiqueta(filtros.get("tipos"), "codigo", f.tipoGestion(), "descripcion")
                + " | Deudor=" + ("P".equals(f.tipoDeudor()) ? "TITULAR" : "C".equals(f.tipoDeudor()) ? "CODEUDOR" : "TODOS")
                + " | Registrador=" + etiqueta(filtros.get("funcionarios"), "id_usuario", f.idFuncionario(), "nombre_completo")
                + " | Abogado=" + etiqueta(filtros.get("abogados"), "id_abogado", f.idAbogado(), "nombre");
    }

    private String etiqueta(List<Map<String, Object>> filas, String clave, Object valor, String nombre) {
        if (valor == null || valor.toString().isBlank()) return "TODOS";
        return filas.stream().filter(x -> Objects.equals(x.get(clave), valor))
                .map(x -> Objects.toString(x.get(nombre), "SIN NOMBRE")).findFirst().orElse("SIN COINCIDENCIA");
    }

    private void registrar(String accion, String modalidad, String formato, String descripcion,
                           GestionesHistorialResumenDTO datos, HttpServletRequest request) {
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA",
                accion + " GESTION DE COBRO POR " + modalidad + formato,
                descripcion + " | Gestiones=" + datos.indicadores().get("total_gestiones")
                        + " | Créditos=" + datos.indicadores().get("creditos_gestionados")
                        + " | Personas=" + datos.indicadores().get("personas_gestionadas"), request);
    }
}
