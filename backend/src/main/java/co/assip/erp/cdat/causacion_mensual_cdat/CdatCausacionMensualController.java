package co.assip.erp.cdat.causacion_mensual_cdat;

import co.assip.erp.cdat.causacion_mensual_cdat.dto.CdatCausacionMensualEntradaDTO;
import co.assip.erp.cdat.causacion_mensual_cdat.dto.CdatCausacionMensualPreviewDTO;
import co.assip.erp.contabilidad.consecutivos_comprobantes.ConsecutivosComprobantesService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/cdat/causacion-mensual-cdat")
@RequiredArgsConstructor
public class CdatCausacionMensualController {

    private static final String PERMISO =
            "CDAT_CAUSACION_MENSUAL_EXECUTE";

    private final CdatCausacionMensualService service;
    private final ConsecutivosComprobantesService consecutivosComprobantesService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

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
    public CdatCausacionMensualPreviewDTO preview(
            @RequestBody CdatCausacionMensualEntradaDTO dto
    ) {

        validarAcceso();

        return service.preview(dto);
    }

    @PostMapping("/aplicar")
    public CdatCausacionMensualPreviewDTO aplicar(
            @RequestBody CdatCausacionMensualEntradaDTO dto,
            HttpServletRequest request
    ) {

        validarAcceso();

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        CdatCausacionMensualPreviewDTO resultado = service.aplicar(
                dto,
                idUsuario
        );

        String codigoAgencia = jdbcTemplate.query(
                "SELECT codigo_agencia FROM general.datos_agencias WHERE id_agencia = ?",
                rs -> rs.next() ? rs.getString(1) : null,
                resultado.getIdAgencia()
        );
        if (codigoAgencia == null || codigoAgencia.isBlank()) {
            codigoAgencia = "NO DISPONIBLE";
        } else {
            codigoAgencia = codigoAgencia.trim();
        }

        String comprobante = (resultado.getTipoComprobante() == null
                ? "" : resultado.getTipoComprobante().trim())
                + "-" + (resultado.getNumeroComprobante() == null
                ? "" : resultado.getNumeroComprobante().trim());

        String descripcion = "CAUSACION MENSUAL CDAT: agencia=" + codigoAgencia
                + "; período=" + resultado.getAnio() + "-"
                + String.format("%02d", resultado.getMes())
                + "; fecha corte=" + resultado.getFechaCorte()
                + "; fecha contable=" + resultado.getFechaContable()
                + "; CDAT procesados=" + resultado.getTotalCdats()
                + "; capital=" + resultado.getTotalCapital()
                + "; intereses=" + resultado.getTotalInteres()
                + "; retención=" + resultado.getTotalRetencion()
                + "; neto=" + resultado.getTotalNeto()
                + "; comprobante=" + comprobante
                + "; estado=" + resultado.getEstado() + ".";

        logEventoService.registrarEvento(
                idUsuario,
                "CDAT",
                "CAUSACION MENSUAL CDAT",
                descripcion,
                request
        );

        return resultado;
    }

    @GetMapping("/listar")
    public List<CdatCausacionMensualPreviewDTO> listar() {

        validarAcceso();

        return service.listar();
    }

    @GetMapping("/{idCausacion}")
    public CdatCausacionMensualPreviewDTO obtenerPorId(
            @PathVariable Long idCausacion
    ) {

        validarAcceso();

        return service.obtenerPorId(idCausacion);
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