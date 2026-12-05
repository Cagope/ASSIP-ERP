package co.assip.erp.cartera.gestion_cobro.tercer_aviso;


import co.assip.erp.cartera.gestion_cobro.tercer_aviso.dto.TercerAvisoResponseDTO;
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
@RequestMapping("/cartera/gestion-cobro/tercer-aviso")
public class TercerAvisoController {

    private final TercerAvisoRepository repository;
    private final TercerAvisoService service;
    private final TercerAvisoBloque bloque;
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
    public TercerAvisoResponseDTO consultar(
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
                "CONSULTAR TERCER AVISO GESTION COBRO",
                "Agencia=" + agencia.get("codigo_agencia")
                    + " | Corte=" + corte + " | Créditos=" + filas.detalle().size(), request);
        return filas;
    }
    public record SolicitudCarta(long idCredito, long idPersona, String pagare, String observacion, LocalDate plazo) {}

    @PostMapping("/individual")
    public org.springframework.http.ResponseEntity<TercerAvisoService.CartaGenerada> generarIndividual(
            @RequestBody SolicitudCarta datos, HttpServletRequest request) throws Exception {
        validarPermisoGestion("CARTERA_GESTION_COBRO_EDIT");
        var agencias = agenciasPermitidas().stream()
                .filter(a -> !"00".equals(a.get("codigo_agencia")))
                .map(a -> (Integer) a.get("id_agencia")).toList();
        var carta = service.generar(datos.idCredito(), datos.idPersona(), datos.pagare(),
                datos.observacion(), datos.plazo(), agencias, sesion.idUsuario());
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA",
                "GENERAR CARTA TERCER AVISO",
                "Pagaré=" + carta.pagare() + " | Destinatario=" + carta.consolidado().destinatario()
                    + " | Tipo=" + carta.consolidado().calidad() + " | Cartas=" + carta.cantidad(), request);
        return org.springframework.http.ResponseEntity.ok()
                .cacheControl(org.springframework.http.CacheControl.noStore())
                .body(carta);
    }

    public record SolicitudBloque(Integer idAgencia, LocalDate corte,
            List<Long> ids, String observacion, LocalDate plazo) {}

    @PostMapping("/bloque")
    public org.springframework.http.ResponseEntity<TercerAvisoBloque.Resultado> generarBloque(
            @RequestBody SolicitudBloque datos, HttpServletRequest request) throws Exception {
        validarPermisoGestion("CARTERA_GESTION_COBRO_EDIT");
        var permitidas = agenciasPermitidas();
        var agencia = permitidas.stream()
                .filter(a -> datos.idAgencia().equals(a.get("id_agencia")))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Agencia no autorizada."));
        List<Integer> ids = "00".equals(agencia.get("codigo_agencia"))
                ? permitidas.stream().filter(a -> !"00".equals(a.get("codigo_agencia")))
                    .map(a -> (Integer) a.get("id_agencia")).toList()
                : List.of(datos.idAgencia());
        var resultado = bloque.generar(datos.corte(), datos.ids(), datos.observacion(), datos.plazo(),
                ids, sesion.idUsuario(), agencia.get("codigo_agencia").toString());
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA", "GENERAR TERCER AVISO EN BLOQUE",
                "Agencia=" + agencia.get("codigo_agencia") + " | Créditos=" + resultado.creditos()
                + " | Cartas=" + resultado.cantidad(), request);
        return org.springframework.http.ResponseEntity.ok()
                .cacheControl(org.springframework.http.CacheControl.noStore()).body(resultado);
    }

}
