package co.assip.erp.cdat.cdats;

import co.assip.erp.cdat.cdats.dto.CdatAperturaPreviewDTO;
import co.assip.erp.cdat.cdats.dto.CdatAsociadoValidacionDTO;
import co.assip.erp.cdat.cdats.dto.CdatFormDTO;
import co.assip.erp.cdat.cdats.dto.CdatListDTO;
import co.assip.erp.cdat.cdats.dto.CdatSaveDTO;
import co.assip.erp.cdat.cdats.dto.CdatSaveResponseDTO;
import co.assip.erp.contabilidad.consecutivos_comprobantes.ConsecutivosComprobantesService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;

@RestController
@RequestMapping("/cdat/cdats")
@RequiredArgsConstructor
public class CdatController {

    private static final String PERMISO_VIEW =
            "CDAT_CUENTAS_VIEW";

    private static final String PERMISO_APERTURA =
            "CDAT_APERTURA_CREATE";

    private final CdatService service;
    private final CdatAperturaContabilizacionService contabilizacionService;
    private final ConsecutivosComprobantesService consecutivosComprobantesService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbc;

    @GetMapping
    public List<CdatListDTO> listar() {

        validarAcceso(PERMISO_VIEW);

        return service.listar();
    }

    @GetMapping("/validar-asociado/{documento}")
    public CdatAsociadoValidacionDTO validarAsociado(
            @PathVariable String documento
    ) {

        validarAcceso(PERMISO_APERTURA);

        return service.validarAsociado(documento);
    }

    @GetMapping("/proximo-codigo")
    public String obtenerProximoCodigo() {

        validarAcceso(PERMISO_APERTURA);

        Integer idAgencia =
                usuarioSesionService.agenciaPrincipal();

        return service.obtenerProximoCodigo(idAgencia);
    }

    @GetMapping("/buscar-cotitular/{documento}")
    public CdatAsociadoValidacionDTO buscarCotitular(
            @PathVariable String documento
    ) {

        validarAcceso(PERMISO_APERTURA);

        return service.buscarCotitular(documento);
    }

    @GetMapping("/cuentas-ahorro")
    public List<Map<String, Object>> buscarCuentasAhorro(
            @RequestParam(required = false) String documento,
            @RequestParam(required = false) String nombres,
            @RequestParam(required = false) String primerApellido,
            @RequestParam(required = false) String segundoApellido,
            @RequestParam(required = false) String codigoCuenta
    ) {

        validarAcceso(PERMISO_APERTURA);

        Integer idAgencia =
                usuarioSesionService.agenciaPrincipal();

        return service.buscarCuentasAhorro(
                documento,
                nombres,
                primerApellido,
                segundoApellido,
                codigoCuenta,
                idAgencia
        );
    }

    @GetMapping("/{idCuentaCdat}")
    public CdatFormDTO obtenerPorId(
            @PathVariable Long idCuentaCdat
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.obtenerPorId(idCuentaCdat);
    }

    @GetMapping("/proximo-comprobante/{idAgencia}/{tipoComprobante}")
    public Map<String, String> obtenerProximoComprobante(
            @PathVariable Integer idAgencia,
            @PathVariable String tipoComprobante
    ) {

        validarAcceso(PERMISO_APERTURA);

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

    @PostMapping("/apertura/preview-contable")
    public CdatAperturaPreviewDTO previewContable(
            @RequestBody CdatSaveDTO dto
    ) {

        validarAcceso(PERMISO_APERTURA);

        return contabilizacionService.previewApertura(dto);
    }

    @PostMapping
    public CdatSaveResponseDTO guardar(
            @RequestBody CdatSaveDTO dto,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_APERTURA);

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        Integer idAgencia =
                usuarioSesionService.agenciaPrincipal();

        CdatSaveResponseDTO respuesta = service.guardar(
                dto,
                idUsuario,
                idAgencia
        );

        // La apertura se audita una sola vez, después de que el servicio
        // transaccional haya finalizado correctamente.
        logEventoService.registrarEvento(
                idUsuario,
                "CDAT",
                "APERTURA CDAT",
                construirDescripcionApertura(dto, respuesta, idAgencia),
                request
        );

        return respuesta;
    }

    /** Descripción de negocio para Auditoría y Revisoría Fiscal. */
    private String construirDescripcionApertura(
            CdatSaveDTO dto, CdatSaveResponseDTO respuesta, Integer idAgencia) {
        Map<String, Object> datos = jdbc.queryForMap("""
                SELECT a.codigo_agencia, v.documento,
                       TRIM(CONCAT_WS(' ', v.primer_apellido, v.segundo_apellido, v.nombres)) AS titular
                FROM general.datos_agencias a
                JOIN reporting.vw_hoja_vida_general_total_extendida v
                  ON v.id_datos_personal = ?
                WHERE a.id_agencia = ?
                LIMIT 1
                """, dto.getIdDatosPersonal(), idAgencia);
        return "APERTURA CDAT: número=" + respuesta.getCodigoCdat()
                + "; agencia=" + datos.get("codigo_agencia")
                + "; cédula titular=" + datos.get("documento")
                + "; nombre titular=" + datos.get("titular")
                + "; fecha apertura=" + dto.getFechaAperturaCdat()
                + "; capital=" + importe(dto.getValorAperturaCdat())
                + "; plazo meses=" + dto.getPlazoMeses()
                + "; plazo días=" + dto.getPlazoDias()
                + "; tasa nominal anual=" + dto.getTasaNominalAnual()
                + "; modalidad=" + dto.getModalidadCdat()
                + "; medios=EFECTIVO=" + importe(dto.getValorEfectivo())
                + ", CHEQUES=" + importe(dto.getValorCheque())
                + ", AHORROS=" + importe(dto.getValorDepositos())
                + ", BANCOS=" + importe(dto.getValorBanco())
                + ", TRASLADOS=" + importe(dto.getValorTrasladosAgencias())
                + "; comprobante=" + respuesta.getTipoComprobante()
                + "-" + respuesta.getNumeroComprobante() + ".";
    }

    private static BigDecimal importe(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private void validarAcceso(String permiso) {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                permiso
        );
    }
}