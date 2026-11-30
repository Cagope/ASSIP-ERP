package co.assip.erp.cartera.costas_judiciales.pagoextraordinario;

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

/** Expone consulta, vista previa y confirmación de pagos y correcciones de costas judiciales. */
@RestController
@RequestMapping("/cartera/costas-judiciales/pago-extraordinario")
@RequiredArgsConstructor
public class PagoExtraordinarioCostasJudicialesController {
    private static final String PERMISO_VIEW = "CARTERA_COSTAS_JUDICIALES_VIEW";
    private static final String PERMISO_EXECUTE = "CARTERA_COSTAS_JUDICIALES_EDIT";

    private final PagoExtraordinarioCostasJudicialesService service;
    private final PagoExtraordinarioCostasJudicialesRepository repository;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbc;

    /** Consulta el saldo actual de costas judiciales del crédito autorizado. */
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

    /** Lista cargos originales para seleccionar la contrapartida de una corrección. */
    @GetMapping("/creditos/{idCredito}/cargos")
    public ResponseEntity<?> consultarCargos(@PathVariable Integer idCredito) {
        validarPermiso(PERMISO_VIEW);
        service.consultarSaldo(idCredito);
        return ResponseEntity.ok(repository.listarCargos(idCredito));
    }

    /** Construye el comprobante CC sin registrar movimientos ni consumir consecutivos. */
    @PostMapping("/vista-previa")
    public ResponseEntity<PagoExtraordinarioCostasJudicialesService.VistaPrevia> previsualizar(
            @RequestBody PagoExtraordinarioCostasJudicialesService.Solicitud solicitud) {
        validarPermiso(PERMISO_VIEW);
        return ResponseEntity.ok(service.previsualizar(solicitud));
    }

    /** Confirma el pago o corrección, registra el CC y publica las operaciones necesarias. */
    @PostMapping("/confirmar")
    @Transactional(rollbackFor = Exception.class)
    public ResponseEntity<PagoExtraordinarioCostasJudicialesService.Resultado> confirmar(
            @RequestBody PagoExtraordinarioCostasJudicialesService.Solicitud solicitud,
            HttpServletRequest request) {
        validarPermiso(PERMISO_EXECUTE);

        // La confirmación conserva las validaciones y movimientos del servicio original.
        // Los datos previos se consultan dentro de la misma transacción.
        var costas = repository.consultarCostas(solicitud.idCredito()).orElseThrow(() ->
                new IllegalArgumentException("El crédito no tiene costas judiciales activas."));
        BigDecimal saldoAnterior = repository.consultarSaldo(costas.idCabecera());
        var resultado = service.confirmar(solicitud);

        Map<String, Object> credito = jdbc.queryForMap("""
                SELECT c.pagare_cartera, dp.documento,
                       TRIM(CONCAT_WS(' ', dp.nombres,
                           dp.primer_apellido, dp.segundo_apellido)) AS titular
                FROM cartera.carteras_creditos c
                JOIN hoja_vida.datos_personales dp
                  ON dp.id_datos_personal = c.id_datos_personal
                WHERE c.id_cartera_credito = ? AND c.id_agencia = ?
                """, solicitud.idCredito(), costas.idAgencia());

        BigDecimal totalAplicado = solicitud.medios().stream()
                .map(PagoExtraordinarioCostasJudicialesService.Medio::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean tieneCorreccion = solicitud.medios().stream()
                .anyMatch(m -> m.forma() == PagoExtraordinarioCostasJudicialesService.Forma.CORRECCION);
        boolean tienePago = solicitud.medios().stream()
                .anyMatch(m -> m.forma() != PagoExtraordinarioCostasJudicialesService.Forma.CORRECCION);
        String accion = tieneCorreccion && tienePago
                ? "PAGAR Y CORREGIR COSTAS JUDICIALES DE CREDITO"
                : tieneCorreccion
                    ? "CORREGIR SALDO DE COSTAS JUDICIALES DE CREDITO"
                    : "PAGAR COSTAS JUDICIALES DE CREDITO";
        String medios = solicitud.medios().stream().map(m -> {
            String detalle = m.forma() + "=" + m.valor();
            if (m.forma() == PagoExtraordinarioCostasJudicialesService.Forma.CAJA) {
                detalle += " (id caja=" + m.idCaja() + ")";
            } else if (m.forma() == PagoExtraordinarioCostasJudicialesService.Forma.DEPOSITOS) {
                detalle += " (id cuenta ahorro=" + m.idCuentaAhorro() + ")";
            }
            return detalle;
        }).collect(Collectors.joining(", "));

        String descripcion = accion
                + ": id crédito=" + solicitud.idCredito()
                + "; pagaré=" + credito.get("pagare_cartera")
                + "; cédula titular=" + credito.get("documento")
                + "; nombre titular=" + credito.get("titular")
                + "; agencia=" + costas.idAgencia()
                + "; id costas judiciales=" + costas.idCabecera()
                + "; id detalle costas=" + resultado.idDetalleCostas()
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
