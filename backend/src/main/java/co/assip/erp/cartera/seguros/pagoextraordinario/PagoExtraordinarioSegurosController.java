package co.assip.erp.cartera.seguros.pagoextraordinario;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Expone consulta, vista previa y confirmación de pagos y correcciones de seguros. */
@RestController
@RequestMapping("/cartera/seguros/pago-extraordinario")
@RequiredArgsConstructor
public class PagoExtraordinarioSegurosController {
    private static final String PERMISO_VIEW = "CARTERA_SEGUROS_ADMIN_VIEW";
    private static final String PERMISO_EXECUTE = "CARTERA_SEGUROS_ADMIN_EDIT";

    private final PagoExtraordinarioSegurosService service;
    private final PagoExtraordinarioSegurosRepository repository;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbc;

    /** Consulta el saldo actual del seguro del crédito autorizado. */
    @GetMapping("/creditos/{idCredito}/saldo")
    public ResponseEntity<java.math.BigDecimal> consultarSaldo(@PathVariable Integer idCredito) {
        validarPermiso(PERMISO_VIEW);
        return ResponseEntity.ok(service.consultarSaldo(idCredito));
    }

    /** Consulta las cuentas de ahorro utilizables por el asociado del crédito. */
    @GetMapping("/creditos/{idCredito}/cuentas-ahorro")
    public ResponseEntity<?> consultarCuentasAhorro(@PathVariable Integer idCredito) {
        validarPermiso(PERMISO_VIEW);
        service.consultarSaldo(idCredito);
        return ResponseEntity.ok(repository.listarCuentasAhorro(idCredito));
    }

    /** Construye el comprobante CC sin registrar movimientos ni consumir consecutivos. */
    @PostMapping("/vista-previa")
    public ResponseEntity<PagoExtraordinarioSegurosService.VistaPrevia> previsualizar(
            @RequestBody PagoExtraordinarioSegurosService.Solicitud solicitud) {
        validarPermiso(PERMISO_VIEW);
        return ResponseEntity.ok(service.previsualizar(solicitud));
    }

    /** Confirma el pago o corrección, registra el CC y publica las operaciones necesarias. */
    @PostMapping("/confirmar")
    @Transactional(rollbackFor = Exception.class)
    public ResponseEntity<PagoExtraordinarioSegurosService.Resultado> confirmar(
            @RequestBody PagoExtraordinarioSegurosService.Solicitud solicitud,
            HttpServletRequest request) {
        validarPermiso(PERMISO_EXECUTE);

        // La confirmación conserva las validaciones y movimientos del servicio original.
        // Los datos previos se consultan dentro de la misma transacción.
        var seguro = repository.consultarSeguro(solicitud.idCredito()).orElseThrow(() ->
                new IllegalArgumentException("El crédito no tiene un seguro activo."));
        BigDecimal saldoAnterior = repository.consultarSaldoSeguro(seguro.idCreditoSeguro());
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

        BigDecimal totalAplicado = solicitud.medios().stream()
                .map(PagoExtraordinarioSegurosService.Medio::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean tieneCorreccion = solicitud.medios().stream()
                .anyMatch(m -> m.forma() == PagoExtraordinarioSegurosService.Forma.CORRECCION);
        boolean tienePago = solicitud.medios().stream()
                .anyMatch(m -> m.forma() != PagoExtraordinarioSegurosService.Forma.CORRECCION);
        String accion = tieneCorreccion && tienePago
                ? "PAGAR Y CORREGIR SEGURO DE CREDITO"
                : tieneCorreccion
                    ? "CORREGIR SALDO DE SEGURO DE CREDITO"
                    : "PAGAR SEGURO DE CREDITO";
        String medios = solicitud.medios().stream().map(m -> {
            String detalle = m.forma() + "=" + m.valor();
            if (m.forma() == PagoExtraordinarioSegurosService.Forma.CAJA) {
                detalle += " (id caja=" + m.idCaja() + ")";
            } else if (m.forma() == PagoExtraordinarioSegurosService.Forma.DEPOSITOS) {
                detalle += " (id cuenta ahorro=" + m.idCuentaAhorro() + ")";
            }
            return detalle;
        }).collect(Collectors.joining(", "));

        String descripcion = accion
                + ": id crédito=" + solicitud.idCredito()
                + "; pagaré=" + credito.get("pagare_cartera")
                + "; cédula titular=" + credito.get("documento")
                + "; nombre titular=" + credito.get("titular")
                + "; agencia=" + seguro.idAgencia()
                + "; id seguro=" + seguro.idCreditoSeguro()
                + "; id detalle=" + resultado.idDetalleSeguro()
                + "; fecha movimiento=" + solicitud.fechaMovimiento()
                + "; saldo anterior=" + saldoAnterior
                + "; valor aplicado=" + totalAplicado
                + "; saldo posterior=" + resultado.saldoPosterior()
                + "; medios=" + medios
                + "; comprobante=" + resultado.tipoComprobante() + "-" + resultado.numeroComprobante()
                + "; movimientos caja=" + resultado.movimientosCaja()
                + "; operación tesorería=" + resultado.operacionTesoreria()
                + "; justificación=" + (solicitud.justificacion() == null
                    ? "" : solicitud.justificacion().trim()) + ".";
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(), "CARTERA", accion, descripcion, request);
        return ResponseEntity.ok(resultado);
    }

    /** Comprueba el permiso funcional del usuario autenticado sin depender del nombre del rol. */
    private void validarPermiso(String permiso) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, permiso);
    }
}
