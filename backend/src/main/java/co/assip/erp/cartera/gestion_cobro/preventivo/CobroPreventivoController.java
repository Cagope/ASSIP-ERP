package co.assip.erp.cartera.gestion_cobro.preventivo;

import co.assip.erp.seguridad.rolespermisos.RolPermisoService;
import co.assip.erp.seguridad.usuariosroles.UsuarioRolService;
import co.assip.erp.cartera.gestion_cobro.preventivo.dto.CobroPreventivoRegistroDTO;
import co.assip.erp.cartera.gestion_cobro.preventivo.dto.CobroPreventivoResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/gestion-cobro/preventivo")
public class CobroPreventivoController {

    private final CobroPreventivoRepository repository;
    private final CobroPreventivoService service;
    private final CobroPreventivoExcel excel;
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

    @GetMapping
    public CobroPreventivoResponseDTO consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam Integer idAgencia,
            HttpServletRequest request) {
        var permitidas = agenciasPermitidas();
        var agencia = permitidas.stream()
                .filter(a -> idAgencia.equals(a.get("id_agencia")))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Seleccione una agencia autorizada."));

        List<Integer> ids = "00".equals(agencia.get("codigo_agencia"))
                ? permitidas.stream()
                    .filter(a -> !"00".equals(a.get("codigo_agencia")))
                    .map(a -> (Integer) a.get("id_agencia"))
                    .toList()
                : List.of(idAgencia);

        var resultado = service.consultar(desde, hasta, ids);
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA",
                "CONSULTAR CUOTAS A VENCER COBRO PREVENTIVO",
                "Agencia=" + agencia.get("codigo_agencia")
                + " - " + agencia.get("nombre_agencia")
                + " | Desde=" + desde + " | Hasta=" + hasta
                + " | Créditos=" + resultado.detalle().stream()
                        .filter(f -> "TITULAR".equals(f.get("calidad"))).count()
                + " | Codeudores=" + resultado.detalle().stream()
                        .filter(f -> "CODEUDOR".equals(f.get("calidad"))).count()
                + " | Registros=" + resultado.detalle().size(), request);
        return resultado;
    }
    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam Integer idAgencia,
            HttpServletRequest request) throws IOException {
        var permitidas = agenciasPermitidas();
        var agencia = permitidas.stream()
                .filter(a -> idAgencia.equals(a.get("id_agencia")))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Seleccione una agencia autorizada."));

        List<Integer> ids = "00".equals(agencia.get("codigo_agencia"))
                ? permitidas.stream()
                    .filter(a -> !"00".equals(a.get("codigo_agencia")))
                    .map(a -> (Integer) a.get("id_agencia"))
                    .toList()
                : List.of(idAgencia);

        var resultado = service.consultar(desde, hasta, ids);
        var archivo = excel.generar(resultado);
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA",
                "EXPORTAR EXCEL CUOTAS A VENCER COBRO PREVENTIVO",
                "Agencia=" + agencia.get("codigo_agencia")
                + " - " + agencia.get("nombre_agencia")
                + " | Desde=" + desde + " | Hasta=" + hasta
                + " | Créditos=" + resultado.detalle().stream()
                        .filter(f -> "TITULAR".equals(f.get("calidad"))).count()
                + " | Codeudores=" + resultado.detalle().stream()
                        .filter(f -> "CODEUDOR".equals(f.get("calidad"))).count()
                + " | Registros=" + resultado.detalle().size()
                + " | Registros proveedor=" + archivo.registrosProveedor(), request);
        String nombre = "CUOTAS_A_VENCER_" + agencia.get("codigo_agencia")
                + "_" + desde + "_" + hasta + ".xlsx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + nombre)
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo.contenido());
    }

    @PostMapping("/registrar")
    public CobroPreventivoRegistroDTO registrar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam Integer idAgencia,
            HttpServletRequest request) {
        validarPermisoGestion("CARTERA_GESTION_COBRO_EDIT");
        var permitidas = agenciasPermitidas();
        var agencia = permitidas.stream()
                .filter(a -> idAgencia.equals(a.get("id_agencia")))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Seleccione una agencia autorizada."));
        List<Integer> ids = "00".equals(agencia.get("codigo_agencia"))
                ? permitidas.stream()
                    .filter(a -> !"00".equals(a.get("codigo_agencia")))
                    .map(a -> (Integer) a.get("id_agencia"))
                    .toList()
                : List.of(idAgencia);
        return service.registrar(desde, hasta, ids, sesion.idUsuario(),
                agencia.get("codigo_agencia") + " - " + agencia.get("nombre_agencia"), request);
    }
}
