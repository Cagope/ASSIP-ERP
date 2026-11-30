package co.assip.erp.cartera.seguros.causacionextraordinaria;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API de consulta, vista previa y confirmación de causaciones extraordinarias de seguros. */
@RestController
@RequestMapping("/cartera/seguros/causacion-extraordinaria")
public class CausacionExtraordinariaSegurosController {
    private static final String PERMISO_VIEW = "CARTERA_SEGUROS_ADMIN_VIEW";
    private static final String PERMISO_EXECUTE = "CARTERA_SEGUROS_ADMIN_EDIT";

    private final CausacionExtraordinariaSegurosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbc;
    private final CausacionExtraordinariaSegurosRepository repository;

    public CausacionExtraordinariaSegurosController(CausacionExtraordinariaSegurosService service,
                                                    UsuarioSesionService usuarioSesionService,
                                                    AccessValidator accessValidator,
                                                    LogEventoService logEventoService,
                                                    JdbcTemplate jdbc,
                                                    CausacionExtraordinariaSegurosRepository repository) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
        this.jdbc = jdbc;
        this.repository = repository;
    }

    /** Consulta la configuración vigente y el cálculo sugerido para el crédito seleccionado. */
    @GetMapping("/creditos/{idCredito}/sugerencia")
    public ResponseEntity<CausacionExtraordinariaSegurosService.Sugerencia> consultarSugerencia(
            @PathVariable Integer idCredito) {
        validarPermiso(PERMISO_VIEW);
        return ResponseEntity.ok(service.consultarSugerencia(idCredito));
    }

    /** Valida la solicitud y devuelve las partidas de la NC sin registrar la causación. */
    @PostMapping("/vista-previa")
    public ResponseEntity<CausacionExtraordinariaSegurosService.VistaPrevia> previsualizar(
            @RequestBody CausacionExtraordinariaSegurosService.Solicitud solicitud) {
        validarPermiso(PERMISO_VIEW);
        return ResponseEntity.ok(service.previsualizar(solicitud));
    }

    /** Confirma la causación extraordinaria y su comprobante contable en una transacción. */
    @PostMapping("/confirmar")
    @Transactional(rollbackFor = Exception.class)
    public ResponseEntity<CausacionExtraordinariaSegurosService.Resultado> confirmar(
            @RequestBody CausacionExtraordinariaSegurosService.Solicitud solicitud,
            HttpServletRequest request) {
        validarPermiso(PERMISO_EXECUTE);

        // La información del seguro se consulta antes de confirmar, sin alterar la causación.
        var seguro = repository.consultarSeguro(solicitud.idCredito()).orElseThrow(() ->
                new IllegalArgumentException("El crédito no tiene un seguro activo."));

        // La confirmación y el evento funcional se ejecutan en una misma transacción.
        var resultado = service.confirmar(solicitud);

        Map<String, Object> credito = jdbc.queryForMap("""
                SELECT c.pagare_cartera, dp.documento,
                       TRIM(CONCAT_WS(' ', dp.nombres,
                           dp.primer_apellido, dp.segundo_apellido)) AS titular
                FROM cartera.carteras_creditos c
                JOIN hoja_vida.datos_personales dp
                  ON dp.id_datos_personal = c.id_datos_personal
                WHERE c.id_cartera_credito = ? AND c.id_agencia = ?
                """, solicitud.idCredito(), seguro.idAgencia());

        String accion = "CAUSAR SEGURO EXTRAORDINARIO DE CREDITO";
        String descripcion = accion
                + ": id crédito=" + solicitud.idCredito()
                + "; pagaré=" + credito.get("pagare_cartera")
                + "; cédula titular=" + credito.get("documento")
                + "; nombre titular=" + credito.get("titular")
                + "; agencia=" + seguro.idAgencia()
                + "; id seguro=" + seguro.idCreditoSeguro()
                + "; id detalle=" + resultado.idDetalle()
                + "; fecha movimiento=" + solicitud.fechaMovimiento()
                + "; saldo base=" + solicitud.saldoBase()
                + "; porcentaje aplicar=" + seguro.porcentajeAplicar()
                + "; valor causado=" + solicitud.valor()
                + "; comprobante=" + resultado.tipoComprobante() + "-" + resultado.numeroComprobante()
                + "; saldo seguro resultante=" + resultado.saldoSeguro()
                + "; justificación=" + solicitud.justificacion().trim() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(), "CARTERA", accion, descripcion, request);
        return ResponseEntity.ok(resultado);
    }

    /** Verifica el permiso funcional del usuario autenticado, independientemente de sus roles. */
    private void validarPermiso(String permiso) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, permiso);
    }
}
