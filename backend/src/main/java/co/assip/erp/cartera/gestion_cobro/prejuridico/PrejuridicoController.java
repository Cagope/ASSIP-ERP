package co.assip.erp.cartera.gestion_cobro.prejuridico;

import co.assip.erp.cartera.gestion_cobro.prejuridico.dto.PrejuridicoSolicitudDTO;
import co.assip.erp.cartera.gestion_cobro.prejuridico.dto.PrejuridicoSeleccionDTO;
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
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/gestion-cobro/prejuridico")
public class PrejuridicoController {

    private final PrejuridicoRepository repository;
    private final PrejuridicoService service;
    private final PrejuridicoBloque bloque;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService auditoria;
    private final UsuarioRolService usuarioRolService;
    private final RolPermisoService rolPermisoService;

    private void validarPermiso(String permiso) {
        boolean autorizado = usuarioRolService.listarVigentes(sesion.idUsuario()).stream()
                .anyMatch(rol -> rolPermisoService.rolTienePermiso(
                        rol.getRol().getIdRol(), permiso));
        if (!autorizado) {
            throw new SecurityException("Acceso denegado. Permiso requerido: " + permiso);
        }
    }

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        validarPermiso("CARTERA_GESTION_COBRO_VIEW");
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        boolean consolidado = accessValidator.tienePermiso(usuario,
                "CARTERA_INFORMES_GENERALES_CONSOLIDADO_VIEW");
        return repository.agencias().stream()
                .filter(a -> "00".equals(a.get("codigo_agencia"))
                        ? consolidado : sesion.tieneAccesoTotal()
                        || sesion.agencias().contains(idAgencia(a)))
                .toList();
    }

    private int idAgencia(Map<String, Object> agencia) {
        return ((Number) agencia.get("id_agencia")).intValue();
    }

    private record Alcance(String codigo, List<Integer> ids) {}

    private Alcance alcance(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("Seleccione una agencia.");
        }
        var permitidas = agencias();
        var agencia = permitidas.stream().filter(a -> idAgencia(a) == id)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Agencia no autorizada."));
        String codigo = agencia.get("codigo_agencia").toString();
        List<Integer> ids = "00".equals(codigo)
                ? permitidas.stream().filter(a -> !"00".equals(a.get("codigo_agencia")))
                        .map(this::idAgencia).toList()
                : List.of(id);
        return new Alcance(codigo, ids);
    }

    @GetMapping("/abogados")
    public List<Map<String, Object>> abogados() {
        validarPermiso("CARTERA_GESTION_COBRO_VIEW");
        return service.abogados();
    }

    @GetMapping
    public List<Map<String, Object>> consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate corte,
            @RequestParam Integer idAgencia,
            @RequestParam String actuacion,
            @RequestParam(defaultValue = "") String buscar,
            HttpServletRequest request) {
        var alcance = alcance(idAgencia);
        var filas = service.consultar(corte, buscar, alcance.ids(), actuacion);
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA",
                "CONSULTAR " + nombreActuacion(actuacion),
                "Agencia=" + alcance.codigo() + " | Corte=" + corte
                        + " | Créditos=" + filas.size(), request);
        return filas;
    }

    @PostMapping("/individual")
    public ResponseEntity<PrejuridicoBloque.Resultado> individual(
            @RequestBody PrejuridicoSolicitudDTO datos, HttpServletRequest request) throws Exception {
        if (datos.seleccion() == null || datos.seleccion().size() != 1) {
            throw new IllegalArgumentException("Seleccione un destinatario.");
        }
        return generar(datos, request, false);
    }

    @PostMapping("/bloque")
    public ResponseEntity<PrejuridicoBloque.Resultado> bloque(
            @RequestBody PrejuridicoSolicitudDTO datos, HttpServletRequest request) throws Exception {
        return generar(datos, request, true);
    }

    private ResponseEntity<PrejuridicoBloque.Resultado> generar(
            PrejuridicoSolicitudDTO datos, HttpServletRequest request, boolean masivo) throws Exception {
        validarPermiso("CARTERA_GESTION_COBRO_EDIT");
        var alcance = alcance(datos.idAgencia());
        String nombre = nombreActuacion(datos.actuacion());
        if (datos.seleccion() == null || datos.seleccion().isEmpty() || datos.idAbogado() == null) {
            throw new IllegalArgumentException("Seleccione abogado y obligaciones.");
        }
        var seleccion = datos.seleccion().stream().map(PrejuridicoSeleccionDTO::aSeleccion).toList();
        var resultado = bloque.generar(datos.actuacion(), datos.corte(), datos.plazo(),
                datos.idAbogado(), seleccion, alcance.ids(), sesion.idUsuario(), masivo, alcance.codigo());
        String detalle = "Agencia=" + alcance.codigo() + " | Corte=" + datos.corte()
                + " | Abogado=" + resultado.abogado()
                + " | Créditos=" + resultado.creditos();
        if (!masivo) {
            detalle += " | Pagaré=" + seleccion.get(0).pagare();
        }
        if ("05".equals(datos.actuacion())) {
            detalle += " | Fecha límite=" + datos.plazo();
            if (masivo) {
                detalle += " | Titulares=" + resultado.titulares()
                        + " | Codeudores=" + resultado.codeudores();
            } else {
                detalle += " | Destinatario=" + resultado.tipoDestinatario()
                        + " | Documento=" + resultado.documento();
            }
            detalle += " | Cartas=" + resultado.cantidad();
        } else {
            detalle += " | Gestiones=" + resultado.cantidad();
        }
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA",
                "GENERAR " + nombre + (masivo ? " EN BLOQUE" : " INDIVIDUAL"), detalle, request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(resultado);
    }

    private String nombreActuacion(String actuacion) {
        if ("08".equals(actuacion)) return "REMISION AL ABOGADO";
        if ("05".equals(actuacion)) return "COBRO PREJURIDICO";
        throw new IllegalArgumentException("Actuación inválida.");
    }
}
