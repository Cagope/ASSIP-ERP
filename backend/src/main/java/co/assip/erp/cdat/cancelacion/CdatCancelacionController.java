package co.assip.erp.cdat.cancelacion;

import co.assip.erp.cdat.cancelacion.dto.CdatCancelacionEntradaDTO;
import co.assip.erp.cdat.cancelacion.dto.CdatCancelacionFiltroDTO;
import co.assip.erp.cdat.cancelacion.dto.CdatCancelacionItemDTO;
import co.assip.erp.cdat.cancelacion.dto.CdatCancelacionPreviewDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.math.BigDecimal;
import co.assip.erp.contabilidad.consecutivos_comprobantes.ConsecutivosComprobantesService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/cdat/cancelacion")
@RequiredArgsConstructor
public class CdatCancelacionController {

    private static final String PERMISO =
            "CDAT_CANCELACION_EXECUTE";

    private final CdatCancelacionService service;
    private final ConsecutivosComprobantesService consecutivosComprobantesService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbc;

    @GetMapping("/{idCuentaCdat}")
    public CdatCancelacionItemDTO obtenerPorId(
            @PathVariable Long idCuentaCdat
    ) {

        validarAcceso();

        return service.obtenerPorId(idCuentaCdat);
    }

    @GetMapping("/proximo-comprobante/{idAgencia}/{tipoComprobante}")
    public Map<String, String> obtenerProximoComprobante(
            @PathVariable Integer idAgencia,
            @PathVariable String tipoComprobante
    ) {

        validarAcceso();

        String numero =
                consecutivosComprobantesService.obtenerNumeroSugerido(
                        tipoComprobante,
                        idAgencia
                );

        return Map.of(
                "numeroComprobante",
                numero
        );
    }

    @GetMapping("/cuentas-ahorro")
    public List<Map<String, Object>> buscarCuentasAhorroDisponibles(
            @RequestParam Integer idDatosPersonal
    ) {
        validarAcceso();

        Integer idAgencia =
                usuarioSesionService.agenciaPrincipal();

        return service.buscarCuentasAhorroDisponibles(
                idDatosPersonal,
                idAgencia
        );
    }

    @PostMapping("/preview")
    public CdatCancelacionPreviewDTO preview(
            @RequestBody CdatCancelacionEntradaDTO input
    ) {

        validarAcceso();

        return service.preview(input);
    }

    @PostMapping("/aplicar")
    public void aplicar(
            @RequestBody CdatCancelacionEntradaDTO input,
            HttpServletRequest request
    ) {
        validarAcceso();

        Integer idUsuario = usuarioSesionService.idUsuario();
        CdatCancelacionItemDTO cdat = service.obtenerPorId(input.getIdCuentaCdat());

        // Se mantiene intacta la ejecución financiera original.
        service.aplicar(input, idUsuario);

        // El comprobante definitivo queda actualizado en input por el servicio.
        boolean renovacion = positivo(input.getValorRenovacion());
        String accion = renovacion ? "CANCELAR Y RENOVAR CDAT" : "CANCELAR CDAT";
        String descripcion = construirDescripcionAuditoria(input, cdat, accion);
        logEventoService.registrarEvento(idUsuario, "CDAT", accion, descripcion, request);
    }

    private String construirDescripcionAuditoria(
            CdatCancelacionEntradaDTO input,
            CdatCancelacionItemDTO cdat,
            String accion
    ) {
        String agencia = jdbc.query(
                "SELECT codigo_agencia FROM general.datos_agencias WHERE id_agencia = ?",
                rs -> rs.next() ? rs.getString(1) : "NO DISPONIBLE",
                cdat.getIdAgencia()
        );

        BigDecimal renovacion = nvl(input.getValorRenovacion());
        BigDecimal disponible = nvl(cdat.getValorDisponible());
        BigDecimal diferencia = disponible.subtract(renovacion);

        return accion + ": número=" + cdat.getCodigoCdat()
                + "; agencia=" + agencia
                + "; cédula titular=" + cdat.getDocumento()
                + "; nombre titular=" + cdat.getNombreCompleto()
                + "; fecha proceso=" + input.getFechaProceso()
                + "; capital=" + nvl(cdat.getValorCapital())
                + "; interés causado=" + nvl(cdat.getValorInteresCausado())
                + "; interés corriente=" + nvl(cdat.getValorInteresCorriente())
                + "; retención=" + nvl(cdat.getValorRetencion())
                + "; disponible=" + disponible
                + "; renovación=" + renovacion
                + "; diferencia=" + diferencia
                + "; medios salida=" + describirMedios(input.getMediosPagoSalida())
                + "; medios entrada=" + describirMedios(input.getMediosPagoEntrada())
                + "; cuenta por pagar=" + nvl(input.getValorCuentaPorPagar())
                + "; comprobante=" + input.getTipoComprobante() + "-" + input.getNumeroComprobante() + ".";
    }

    private String describirMedios(co.assip.erp.cajas.medios_pago.dto.MediosPagoDTO medios) {
        if (medios == null) {
            return "NINGUNO";
        }
        return "EFECTIVO=" + nvl(medios.getValorEfectivo())
                + ", CHEQUES=" + nvl(medios.getValorCheques())
                + ", AHORROS=" + nvl(medios.getValorDepositos())
                + ", BANCOS=" + nvl(medios.getValorBancos())
                + ", TRASLADOS=" + nvl(medios.getValorTrasladosAgencias());
    }

    private static BigDecimal nvl(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private static boolean positivo(BigDecimal valor) {
        return nvl(valor).compareTo(BigDecimal.ZERO) > 0;
    }

    @PostMapping("/buscar")
    public List<CdatCancelacionItemDTO> buscar(
            @RequestBody CdatCancelacionFiltroDTO filtro
    ) {

        validarAcceso();

        return service.buscar(filtro);
    }

    private void validarAcceso() {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO
        );
    }
}