
package co.assip.erp.cartera.reversion_pagos;

import co.assip.erp.cartera.pago_cuotas_v1.PagoCuotasV1Repository;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDate;
import java.util.List;

/** Controla las consultas y confirmaciones de reversión de pagos de Cartera. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/reversion-pagos")
public class ReversionPagosController {
    private static final String PERMISO_CONSULTAR = "CARTERA_PAGO_CUOTAS_REVERSION_VIEW";
    private static final String PERMISO_REVERSAR = "CARTERA_PAGO_CUOTAS_REVERSAR";
    private final ReversionPagosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    /** Lista los créditos del asociado previa validación de acceso. */
    @GetMapping("/asociados/{idAsociado}/creditos")
    public List<PagoCuotasV1Repository.CreditoResumen> listarCreditos(@PathVariable Integer idAsociado) {
        validarAutorizacion(PERMISO_CONSULTAR);
        return service.listarCreditos(idAsociado);
    }

    /** Consulta la elegibilidad del pago seleccionado. */
    @GetMapping("/pagos/{idPago}/vista-previa")
    public ReversionPagosService.VistaPrevia vistaPrevia(@PathVariable Long idPago) {
        validarAutorizacion(PERMISO_CONSULTAR);
        return service.consultarVistaPrevia(idPago);
    }

    /** Consulta los movimientos del comprobante contable contrario. */
    @GetMapping("/pagos/{idPago}/comprobante-contrario")
    public ReversionPagosService.ComprobanteContrario comprobanteContrario(@PathVariable Long idPago) {
        validarAutorizacion(PERMISO_CONSULTAR);
        return service.consultarComprobanteContrario(idPago);
    }

    /** Consulta las condiciones de restitución del estado del crédito. */
    @GetMapping("/pagos/{idPago}/estado-restitucion")
    public ReversionPagosRepository.EstadoRestitucion estadoRestitucion(@PathVariable Long idPago) {
        validarAutorizacion(PERMISO_CONSULTAR);
        return service.consultarEstadoRestitucion(idPago);
    }

    /** Lista los pagos originales del crédito seleccionado. */
    @GetMapping("/creditos/{idCredito}/pagos")
    public List<ReversionPagosRepository.PagoOriginal> listarPagos(@PathVariable Integer idCredito) {
        validarAutorizacion(PERMISO_CONSULTAR);
        return service.listarPagos(idCredito);
    }

    /** Confirma y audita la reversión en la misma transacción financiera. */
    @PostMapping("/pagos/{idPago}/confirmar")
    @Transactional(rollbackFor = Exception.class)
    public ReversionPagosService.ResultadoReversion confirmar(
            @PathVariable Long idPago,
            @Valid @RequestBody ConfirmarReversionRequest request,
            HttpServletRequest peticionHttp) {
        validarAutorizacion(PERMISO_REVERSAR);

        // Se consulta el pago original antes de que cambie a REVERSADO.
        var original = service.consultarVistaPrevia(idPago).pago();
        var identificacion = jdbcTemplate.queryForMap("""
                SELECT c.pagare_cartera AS pagare,
                       dp.documento AS documento,
                       TRIM(CONCAT_WS(' ', dp.nombres,
                           dp.primer_apellido, dp.segundo_apellido)) AS titular
                  FROM cartera.carteras_creditos c
                  JOIN hoja_vida.datos_personales dp
                    ON dp.id_datos_personal = c.id_datos_personal
                 WHERE c.id_cartera_credito = ?
                """, original.idCredito());

        var resultado = service.confirmarReversion(
                idPago, request.fechaReversion(), request.motivo().trim());

        String accion = "REVERSAR PAGO DE CUOTAS DE CREDITO";
        String descripcion = accion
                + ": id pago=" + idPago
                + "; pagaré=" + identificacion.get("pagare")
                + "; cédula titular=" + identificacion.get("documento")
                + "; nombre titular=" + identificacion.get("titular")
                + "; id crédito=" + original.idCredito()
                + "; agencia=" + original.idAgencia()
                + "; fecha pago original=" + original.fechaPago()
                + "; valor pago original=" + original.valor()
                + "; medios originales=" + original.mediosRecaudoJson()
                + "; comprobante original=" + original.tipoComprobante()
                + "-" + original.numeroComprobante()
                + "; comprobante reversión=CC-" + resultado.numeroComprobante()
                + "; fecha reversión=" + request.fechaReversion()
                + "; motivo=" + request.motivo().trim()
                + "; saldo restituido=" + resultado.saldoRestituido()
                + "; ahorros devueltos=" + resultado.valorAhorros()
                + "; caja pendiente=" + resultado.valorCajaPendiente()
                + "; estado pago=REVERSADO.";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CARTERA", accion, descripcion, peticionHttp);
        return resultado;
    }

    /** Exige el permiso funcional de cualquiera de los roles vigentes del usuario. */
    private void validarAutorizacion(String codigoPermiso) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, codigoPermiso);
    }

    /** Recibe la fecha y el motivo obligatorios de la reversión. */
    public record ConfirmarReversionRequest(
            @NotNull LocalDate fechaReversion,
            @NotBlank String motivo
    ) {}
}
