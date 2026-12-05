package co.assip.erp.cartera.gestion_cobro.llamadas;

import co.assip.erp.cartera.gestion_cobro.llamadas.dto.LlamadasRegistroDTO;

import co.assip.erp.cartera.gestion_cobro.llamadas.dto.LlamadasResponseDTO;
import co.assip.erp.seguridad.rolespermisos.RolPermisoService;
import co.assip.erp.seguridad.usuariosroles.UsuarioRolService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/gestion-cobro/llamadas")
public class LlamadasController {

    private final LlamadasRepository repository;
    private final LlamadasService service;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService auditoria;
    private final UsuarioRolService usuarioRolService;
    private final RolPermisoService rolPermisoService;

    private void validarPermisoGestion(String permiso) {
        boolean autorizado = usuarioRolService.listarVigentes(sesion.idUsuario()).stream()
                .anyMatch(rol -> rolPermisoService.rolTienePermiso(
                        rol.getRol().getIdRol(), permiso));
        if (!autorizado) {
            throw new SecurityException("Acceso denegado. Permiso requerido: " + permiso);
        }
    }

    // Permisos específicos de gestión de cobro.
    private static final String PERMISO = "CARTERA_GESTION_COBRO_VIEW";
    private static final String CONSOLIDADO =
            "CARTERA_INFORMES_GENERALES_CONSOLIDADO_VIEW";

    private Usuario usuarioActual() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        return usuario;
    }

    private List<Map<String, Object>> agenciasPermitidas() {
        validarPermisoGestion(PERMISO);
        boolean total = sesion.tieneAccesoTotal();
        boolean consolidado = accessValidator.tienePermiso(usuarioActual(), CONSOLIDADO);
        List<Integer> autorizadas = sesion.agencias();
        return repository.agencias().stream()
                .filter(a -> "00".equals(a.get("codigo_agencia"))
                        ? consolidado : total || autorizadas.contains(a.get("id_agencia")))
                .toList();
    }

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        return agenciasPermitidas();
    }

    @GetMapping("/resultados")
    public List<Map<String, Object>> resultados() {
        validarPermisoGestion(PERMISO);
        return repository.resultados();
    }

    @GetMapping
    public LlamadasResponseDTO consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate corte,
            @RequestParam Integer idAgencia,
            @RequestParam(defaultValue = "") String buscar,
            HttpServletRequest request) {
        var permitidas = agenciasPermitidas();
        var agencia = permitidas.stream()
                .filter(a -> idAgencia.equals(a.get("id_agencia")))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Agencia no autorizada."));
        List<Integer> ids = "00".equals(agencia.get("codigo_agencia"))
                ? permitidas.stream()
                    .filter(a -> !"00".equals(a.get("codigo_agencia")))
                    .map(a -> (Integer) a.get("id_agencia")).toList()
                : List.of(idAgencia);
        var filas = service.consultar(corte, buscar, ids);
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA",
                "CONSULTAR LLAMADAS GESTION COBRO",
                "Agencia=" + agencia.get("codigo_agencia")
                    + " | Corte=" + corte + " | Créditos=" + filas.detalle().size(), request);
        return filas;
    }
    @GetMapping("/exportar")
    public org.springframework.http.ResponseEntity<byte[]> exportar(
            @RequestParam LocalDate corte,
            @RequestParam Integer idAgencia,
            @RequestParam(defaultValue = "") String buscar,
            @RequestParam(defaultValue = "") String linea,
            @RequestParam(defaultValue = "0") int moraMin,
            @RequestParam(defaultValue = "2147483647") int moraMax,
            @RequestParam String formato,
            HttpServletRequest request) throws Exception {
        if (!List.of("pdf", "xlsx").contains(formato) || moraMin < 0 || moraMax < moraMin) {
            throw new IllegalArgumentException("Filtros de exportación inválidos.");
        }
        var permitidas = agenciasPermitidas();
        var agencia = permitidas.stream()
                .filter(a -> idAgencia.equals(a.get("id_agencia")))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Agencia no autorizada."));
        List<Integer> ids = "00".equals(agencia.get("codigo_agencia"))
                ? permitidas.stream().filter(a -> !"00".equals(a.get("codigo_agencia")))
                    .map(a -> (Integer) a.get("id_agencia")).toList()
                : List.of(idAgencia);
        var filas = service.consultar(corte, buscar, ids).detalle().stream()
                .filter(x -> linea.isEmpty() || linea.equals(x.get("codigo_linea_credito")))
                .filter(x -> {
                    int mora = ((Number) x.get("dias_mora")).intValue();
                    return mora >= moraMin && mora <= moraMax;
                }).toList();
        String encabezado = "Agencia: " + agencia.get("codigo_agencia") + " - "
                + agencia.get("nombre_agencia") + " | Corte: " + corte;
        byte[] archivo = "pdf".equals(formato)
                ? LlamadasExportacion.pdf(encabezado, filas)
                : LlamadasExportacion.excel(encabezado, filas);
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA", "EXPORTAR LLAMADAS GESTION COBRO",
                encabezado + " | Formato=" + formato + " | Créditos=" + filas.size(), request);
        return org.springframework.http.ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=llamadas-" + corte + "." + formato)
                .contentType(org.springframework.http.MediaType.parseMediaType("pdf".equals(formato)
                        ? "application/pdf" : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    @PostMapping("/gestiones")
    public Map<String, Object> guardar(
            @RequestBody LlamadasRegistroDTO datos, HttpServletRequest request) {
        validarPermisoGestion("CARTERA_GESTION_COBRO_EDIT");
        var agencias = agenciasPermitidas().stream()
                .filter(a -> !"00".equals(a.get("codigo_agencia")))
                .map(a -> (Integer) a.get("id_agencia")).toList();
        var gestion = service.guardar(datos, agencias, sesion.idUsuario());
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA",
                "REGISTRAR LLAMADA GESTION COBRO",
                "Pagaré=" + gestion.get("pagare") + " | Resultado="
                        + gestion.get("resultado"), request);
        return Map.of("mensaje", "Gestión registrada correctamente.");
    }


    @GetMapping("/historial/{credito}")
    public List<Map<String, Object>> historial(
            @PathVariable long credito, HttpServletRequest request) {
        var agencias = agenciasPermitidas().stream()
                .filter(a -> !"00".equals(a.get("codigo_agencia")))
                .map(a -> (Integer) a.get("id_agencia")).toList();
        var historial = repository.historial(credito, agencias);
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA",
                "CONSULTAR HISTORIAL GESTION COBRO",
                "Pagaré=" + repository.pagare(credito)
                        + " | Registros=" + historial.size(), request);
        return historial;
    }

}
