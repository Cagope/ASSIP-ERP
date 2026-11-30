package co.assip.erp.cdat.liquidacion_diaria;

import co.assip.erp.cdat.liquidacion_diaria.dto.CdatLiquidacionDiariaEntradaDTO;
import co.assip.erp.cdat.liquidacion_diaria.dto.CdatLiquidacionDiariaPreviewDTO;
import co.assip.erp.contabilidad.consecutivos_comprobantes.ConsecutivosComprobantesService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/cdat/liquidacion-diaria")
@RequiredArgsConstructor
public class CdatLiquidacionDiariaController {

    private static final String PERMISO =
            "CDAT_LIQUIDACION_DIARIA_EXECUTE";

    private final CdatLiquidacionDiariaService service;
    private final ConsecutivosComprobantesService consecutivosComprobantesService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbc;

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

    @PostMapping("/preview")
    public CdatLiquidacionDiariaPreviewDTO preview(
            @RequestBody CdatLiquidacionDiariaEntradaDTO input
    ) {

        validarAcceso();

        return service.preview(input);
    }

    @PostMapping("/aplicar")
    public void aplicar(
            @RequestBody CdatLiquidacionDiariaEntradaDTO input,
            HttpServletRequest request
    ) {

        validarAcceso();

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        service.aplicar(
                input,
                idUsuario
        );

        // Leer los totales efectivamente persistidos, no recalcular la liquidación.
        Map<String, Object> control = jdbc.queryForMap("""
                SELECT a.codigo_agencia,
                       l.fecha_liquidacion,
                       l.fecha_contable,
                       l.total_cdats,
                       l.total_interes,
                       l.total_retencion,
                       l.total_neto,
                       l.total_trasladado_depositos,
                       l.total_no_trasladado,
                       l.tipo_comprobante,
                       l.numero_comprobante
                FROM cdat.liquidaciones_diarias_control l
                JOIN general.datos_agencias a ON a.id_agencia = l.id_agencia
                WHERE l.id_agencia = ? AND l.fecha_liquidacion = ?
                """, input.getIdAgencia(), input.getFechaLiquidacion());

        String descripcion = "LIQUIDACION DIARIA CDAT: agencia=" + control.get("codigo_agencia")
                + "; fecha liquidación=" + control.get("fecha_liquidacion")
                + "; fecha contable=" + control.get("fecha_contable")
                + "; CDAT procesados=" + control.get("total_cdats")
                + "; intereses=" + control.get("total_interes")
                + "; retención=" + control.get("total_retencion")
                + "; neto=" + control.get("total_neto")
                + "; trasladado a depósitos=" + control.get("total_trasladado_depositos")
                + "; no trasladado=" + control.get("total_no_trasladado")
                + "; comprobante=" + control.get("tipo_comprobante")
                + "-" + control.get("numero_comprobante") + ".";

        logEventoService.registrarEvento(
                idUsuario, "CDAT", "LIQUIDACION DIARIA CDAT", descripcion, request
        );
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