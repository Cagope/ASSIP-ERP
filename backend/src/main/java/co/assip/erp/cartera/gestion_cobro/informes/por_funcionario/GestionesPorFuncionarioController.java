package co.assip.erp.cartera.gestion_cobro.informes.por_funcionario;

import java.util.*;
import java.time.LocalDate;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.cartera.gestion_cobro.informes.por_funcionario.dto.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/gestion-cobro/informes/por-funcionario")
public class GestionesPorFuncionarioController {
    private static final String PERMISO = "CARTERA_GESTION_COBRO_INFORMES_VIEW";
    private static final String CONSOLIDADO = "CARTERA_INFORMES_GENERALES_CONSOLIDADO_VIEW";
    private final GestionesPorFuncionarioRepository repository;
    private final GestionesPorFuncionarioService service;
    private final GestionesPorFuncionarioExcel excel;
    private final GestionesPorFuncionarioPdf pdf;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService auditoria;

    private Usuario usuario() {
        var u = new Usuario();
        u.setIdUsuario(sesion.idUsuario());
        return u;
    }

    private List<Map<String, Object>> agencias() {
        accessValidator.validarAcceso(usuario(), PERMISO);
        boolean admin = sesion.tieneAccesoTotal();
        var asignadas = sesion.agencias();
        return repository.agencias().stream()
                .filter(a -> !"00".equals(Objects.toString(a.get("codigo_agencia"), "").trim()))
                .filter(a -> admin || asignadas.contains(id(a)))
                .toList();
    }

    private Integer id(Map<String, Object> a) {
        return ((Number)a.get("id_agencia")).intValue();
    }

    private record Alcance(String nombre, List<Integer> ids) {}

    private Alcance alcance(Integer idAgencia) {
        var permitidas = agencias();
        if (permitidas.isEmpty()) {
            throw new SecurityException("No tiene agencias autorizadas.");
        }
        if (idAgencia == null) {
            return new Alcance("TODAS LAS AUTORIZADAS", permitidas.stream().map(this::id).toList());
        }
        var a = permitidas.stream().filter(x -> id(x).equals(idAgencia)).findFirst()
                .orElseThrow(() -> new SecurityException("Agencia no autorizada."));
        return new Alcance(a.get("codigo_agencia") + " - " + a.get("nombre_agencia"), List.of(idAgencia));
    }

    @GetMapping("/agencias")
    public List<Map<String, Object>> catalogoAgencias(HttpServletRequest request) {
        var datos = agencias();
        request.setAttribute("ASSIP_AUDITORIA_FUNCIONAL_CONFIRMADA", true);
        return datos;
    }

    @GetMapping("/filtros")
    public Map<String, List<Map<String, Object>>> filtros(
            @RequestParam(required = false) Integer idAgencia, HttpServletRequest request) {
        var datos = repository.filtros(alcance(idAgencia).ids());
        request.setAttribute("ASSIP_AUDITORIA_FUNCIONAL_CONFIRMADA", true);
        return datos;
    }

    @GetMapping
    public GestionesPorFuncionarioResumenDTO consultar(@ModelAttribute GestionesPorFuncionarioFiltroDTO f,
                                                     HttpServletRequest request) {
        var a = alcance(f.idAgencia());
        var datos = service.consultar(f, a.ids());
        registrar("CONSULTAR", "", descripcion(f, a), datos, request);
        return datos;
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportarExcel(@ModelAttribute GestionesPorFuncionarioFiltroDTO f,
                                                HttpServletRequest request) throws Exception {
        return exportar(f, request, true);
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> exportarPdf(@ModelAttribute GestionesPorFuncionarioFiltroDTO f,
                                              HttpServletRequest request) throws Exception {
        return exportar(f, request, false);
    }

    private ResponseEntity<byte[]> exportar(GestionesPorFuncionarioFiltroDTO f,
                                            HttpServletRequest request, boolean xlsx) throws Exception {
        var a = alcance(f.idAgencia());
        var datos = service.consultar(f, a.ids());
        String descripcion = descripcion(f, a);
        byte[] bytes = xlsx ? excel.generar(datos, descripcion) : pdf.generar(datos, descripcion);
        registrar("EXPORTAR", xlsx ? " EXCEL" : " PDF", descripcion, datos, request);
        String nombre = "Gestiones-cobro-" + f.desde() + "-" + f.hasta() + (xlsx ? ".xlsx" : ".pdf");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .contentType(MediaType.parseMediaType(xlsx
                        ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" : "application/pdf"))
                .body(bytes);
    }

    private String descripcion(GestionesPorFuncionarioFiltroDTO f, Alcance a) {
        var filtros = repository.filtros(a.ids());
        return "Agencia=" + a.nombre() + " | Desde=" + f.desde() + " | Hasta=" + f.hasta()
                + " | Gestión=" + etiqueta(filtros.get("tipos"), "codigo", f.tipoGestion(), "descripcion")
                + " | Deudor=" + ("P".equals(f.tipoDeudor()) ? "TITULAR" : "C".equals(f.tipoDeudor()) ? "CODEUDOR" : "TODOS")
                + " | Registrador=" + etiqueta(filtros.get("funcionarios"), "id_usuario", f.idFuncionario(), "nombre_completo")
;
    }

    private String etiqueta(List<Map<String, Object>> filas, String clave, Object valor, String nombre) {
        if (valor == null || valor.toString().isBlank()) return "TODOS";
        return filas.stream().filter(x -> Objects.equals(x.get(clave), valor))
                .map(x -> Objects.toString(x.get(nombre), "SIN NOMBRE")).findFirst().orElse("SIN COINCIDENCIA");
    }

    private void registrar(String accion, String formato, String descripcion,
                           GestionesPorFuncionarioResumenDTO datos, HttpServletRequest request) {
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA",
                accion + " GESTION DE COBRO POR FUNCIONARIO" + formato,
                descripcion + " | Gestiones=" + datos.indicadores().get("total_gestiones")
                        + " | Créditos=" + datos.indicadores().get("creditos_gestionados")
                        + " | Personas=" + datos.indicadores().get("personas_gestionadas"), request);
    }
}
