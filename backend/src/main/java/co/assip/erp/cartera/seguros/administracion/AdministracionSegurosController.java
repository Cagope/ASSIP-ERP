package co.assip.erp.cartera.seguros.administracion;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.Objects;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** API de consulta, creación y edición de seguros asociados a créditos desembolsados. */
@RestController
@RequestMapping("/cartera/administracion-seguros")
public class AdministracionSegurosController {
    private static final String PERMISO_VIEW = "CARTERA_SEGUROS_ADMIN_VIEW";
    private static final String PERMISO_EDIT = "CARTERA_SEGUROS_ADMIN_EDIT";

    private final AdministracionSegurosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbc;

    public AdministracionSegurosController(
            AdministracionSegurosService service,
            UsuarioSesionService usuarioSesionService,
            AccessValidator accessValidator,
            LogEventoService logEventoService,
            JdbcTemplate jdbc) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
        this.jdbc = jdbc;
    }

    /** Consulta todas las configuraciones de un crédito, incluso las inactivas. */
    @GetMapping("/creditos/{idCredito}")
    public ResponseEntity<List<AdministracionSegurosRepository.SeguroCredito>> consultar(
            @PathVariable Integer idCredito,
            @RequestParam Integer idAgencia) {
        validarPermiso(PERMISO_VIEW);
        return ResponseEntity.ok(service.consultar(idCredito, idAgencia));
    }

    /** Consulta el porcentaje base parametrizado para la agencia autorizada. */
    @GetMapping("/parametros/porcentaje-base")
    public ResponseEntity<BigDecimal> consultarPorcentajeBase(
            @RequestParam Integer idAgencia) {
        validarPermiso(PERMISO_VIEW);
        if (idAgencia == null || idAgencia <= 0) {
            throw new IllegalArgumentException("La agencia indicada no es válida.");
        }
        SecurityUtils.validarAgencia(idAgencia);
        return ResponseEntity.ok(service.consultarPorcentajeBaseSeguro(idAgencia));
    }

    /** Crea una configuración únicamente cuando el crédito todavía no tiene seguro. */
    @PostMapping("/creditos/{idCredito}")
    @Transactional(rollbackFor = Exception.class)
    public ResponseEntity<Integer> crear(
            @PathVariable Integer idCredito,
            @RequestParam Integer idAgencia,
            @RequestBody AdministracionSegurosRepository.ConfiguracionSeguro configuracion,
            HttpServletRequest request) {
        validarPermiso(PERMISO_EDIT);
        Integer idSeguro = service.crear(idCredito, idAgencia, configuracion);
        var creado = obtenerSeguro(idCredito, idAgencia, idSeguro);
        registrar("CREAR SEGURO DE CREDITO",
                datosCredito(idCredito, idAgencia)
                        + "; id seguro=" + idSeguro
                        + "; condiciones nuevas: " + detalle(creado), request);
        return ResponseEntity.ok(idSeguro);
    }

    /** Actualiza el seguro existente y registra su configuración anterior para auditoría. */
    @PutMapping("/creditos/{idCredito}/seguros/{idCreditoSeguro}")
    @Transactional(rollbackFor = Exception.class)
    public ResponseEntity<Void> editar(
            @PathVariable Integer idCredito,
            @PathVariable Integer idCreditoSeguro,
            @RequestParam Integer idAgencia,
            @RequestBody EdicionSeguroRequest solicitud,
            HttpServletRequest request) {
        validarPermiso(PERMISO_EDIT);
        if (solicitud == null || solicitud.configuracion() == null || solicitud.activo() == null) {
            throw new IllegalArgumentException(
                    "Debe indicar las condiciones del seguro y su estado activo.");
        }
        var anterior = obtenerSeguro(idCredito, idAgencia, idCreditoSeguro);
        service.editar(
                idCredito,
                idAgencia,
                idCreditoSeguro,
                solicitud.configuracion(),
                solicitud.activo());
        var posterior = obtenerSeguro(idCredito, idAgencia, idCreditoSeguro);
        if (!mismaConfiguracion(anterior, posterior)) {
            String accion;
            if (anterior.activo() && !posterior.activo()) {
                accion = "DESACTIVAR SEGURO DE CREDITO";
            } else if (!anterior.activo() && posterior.activo()) {
                accion = "ACTIVAR SEGURO DE CREDITO";
            } else {
                accion = "MODIFICAR SEGURO DE CREDITO";
            }
            registrar(accion,
                    datosCredito(idCredito, idAgencia)
                            + "; id seguro=" + idCreditoSeguro
                            + "; condiciones anteriores: " + detalle(anterior)
                            + "; condiciones nuevas: " + detalle(posterior), request);
        }
        return ResponseEntity.noContent().build();
    }

    /** Consulta la configuración real persistida, no los valores enviados por el navegador. */
    private AdministracionSegurosRepository.SeguroCredito obtenerSeguro(
            Integer idCredito, Integer idAgencia, Integer idSeguro) {
        return service.consultar(idCredito, idAgencia).stream()
                .filter(s -> Objects.equals(s.idCreditoSeguro(), idSeguro))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró la configuración del seguro para auditoría."));
    }

    /** Identifica al titular y al crédito mediante sus datos de negocio. */
    private String datosCredito(Integer idCredito, Integer idAgencia) {
        Map<String, Object> datos = jdbc.queryForMap("""
                SELECT c.pagare_cartera, dp.documento,
                       TRIM(CONCAT_WS(' ', dp.nombres,
                           dp.primer_apellido, dp.segundo_apellido)) AS titular
                FROM cartera.carteras_creditos c
                JOIN hoja_vida.datos_personales dp
                  ON dp.id_datos_personal = c.id_datos_personal
                WHERE c.id_cartera_credito = ? AND c.id_agencia = ?
                """, idCredito, idAgencia);
        return "id crédito=" + idCredito
                + "; pagaré=" + datos.get("pagare_cartera")
                + "; cédula titular=" + datos.get("documento")
                + "; nombre titular=" + datos.get("titular")
                + "; agencia=" + idAgencia;
    }

    /** Evita registrar modificaciones cuando el servicio no efectuó cambios. */
    private boolean mismaConfiguracion(
            AdministracionSegurosRepository.SeguroCredito a,
            AdministracionSegurosRepository.SeguroCredito b) {
        return Objects.equals(a.idCreditoSeguro(), b.idCreditoSeguro())
                && igualDecimal(a.porcentajeBaseSeguro(), b.porcentajeBaseSeguro())
                && igualDecimal(a.porcentajeExtraprima(), b.porcentajeExtraprima())
                && igualDecimal(a.porcentajeAplicar(), b.porcentajeAplicar())
                && Objects.equals(a.tipoCobroSeguro(), b.tipoCobroSeguro())
                && Objects.equals(a.fechaInicialCobro(), b.fechaInicialCobro())
                && igualDecimal(a.porcentajeAuxilioEntidad(), b.porcentajeAuxilioEntidad())
                && a.sobreSaldoActual() == b.sobreSaldoActual()
                && a.incluyeInteresesCausados() == b.incluyeInteresesCausados()
                && a.entidadAsumeSeguroBase() == b.entidadAsumeSeguroBase()
                && a.activo() == b.activo();
    }

    private boolean igualDecimal(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            return a == b;
        }
        return a.compareTo(b) == 0;
    }

    private String detalle(AdministracionSegurosRepository.SeguroCredito s) {
        return "base=" + s.porcentajeBaseSeguro()
                + ", extraprima=" + s.porcentajeExtraprima()
                + ", porcentaje aplicar=" + s.porcentajeAplicar()
                + ", tipo cobro=" + s.tipoCobroSeguro()
                + ", fecha inicial=" + s.fechaInicialCobro()
                + ", auxilio entidad=" + s.porcentajeAuxilioEntidad()
                + ", sobre saldo=" + s.sobreSaldoActual()
                + ", incluye intereses=" + s.incluyeInteresesCausados()
                + ", entidad asume base=" + s.entidadAsumeSeguroBase()
                + ", activo=" + s.activo();
    }

    private void registrar(String accion, String descripcion, HttpServletRequest request) {
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(), "CARTERA", accion,
                accion + ": " + descripcion + ".", request);
    }

    /** Valida autorización funcional del usuario de sesión, sin depender del nombre de su rol. */
    private void validarPermiso(String permiso) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, permiso);
    }

    /** Datos de edición; el identificador del seguro se obtiene de la ruta. */
    public record EdicionSeguroRequest(
            AdministracionSegurosRepository.ConfiguracionSeguro configuracion,
            Boolean activo) {
    }
}