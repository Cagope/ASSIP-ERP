package co.assip.erp.cdat.cierre_mensual_cdat;

import co.assip.erp.cdat.cierre_mensual_cdat.dto.CdatCierreMensualEntradaDTO;
import co.assip.erp.cdat.cierre_mensual_cdat.dto.CdatCierreMensualPreviewDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;

@RestController
@RequestMapping("/cdat/cierre-mensual-cdat")
@RequiredArgsConstructor
public class CdatCierreMensualController {

    private static final String PERMISO =
            "CDAT_CIERRE_MENSUAL_EXECUTE";

    private final CdatCierreMensualService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbc;

    @PostMapping("/preview")
    public CdatCierreMensualPreviewDTO preview(
            @RequestBody CdatCierreMensualEntradaDTO dto
    ) {

        validarAcceso();

        return service.preview(dto);
    }

    @PostMapping("/aplicar")
    public CdatCierreMensualPreviewDTO aplicar(
            @RequestBody CdatCierreMensualEntradaDTO dto,
            HttpServletRequest request
    ) {

        validarAcceso();

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        CdatCierreMensualPreviewDTO resultado = service.aplicar(dto, idUsuario);
        String agencia = codigoAgencia(resultado.getIdAgencia());
        String descripcion = "CIERRE MENSUAL CDAT: agencia=" + agencia
                + "; período=" + resultado.getAnio() + "-"
                + String.format("%02d", resultado.getMes())
                + "; fecha corte=" + resultado.getFechaCorte()
                + "; CDAT incluidos=" + resultado.getTotalCdats()
                + "; capital total=" + resultado.getTotalCapital()
                + "; estado=" + resultado.getEstado() + ".";
        logEventoService.registrarEvento(idUsuario, "CDAT", "GENERAR CIERRE MENSUAL CDAT", descripcion, request);
        return resultado;
    }

    @GetMapping("/listar")
    public List<CdatCierreMensualPreviewDTO> listar() {

        validarAcceso();

        return service.listar();
    }

    @GetMapping("/{idCierre}")
    public CdatCierreMensualPreviewDTO obtenerPorId(
            @PathVariable Long idCierre
    ) {

        validarAcceso();

        return service.obtenerPorId(idCierre);
    }

    @DeleteMapping("/{idCierre}")
    public void eliminar(
            @PathVariable Long idCierre,
            HttpServletRequest request
    ) {

        validarAcceso();
        CdatCierreMensualPreviewDTO cierre = service.obtenerPorId(idCierre);
        service.eliminar(idCierre);
        String descripcion = "ELIMINAR CIERRE MENSUAL CDAT: agencia=" + codigoAgencia(cierre.getIdAgencia())
                + "; período=" + cierre.getAnio() + "-" + String.format("%02d", cierre.getMes())
                + "; fecha corte=" + cierre.getFechaCorte()
                + "; CDAT incluidos=" + cierre.getTotalCdats()
                + "; capital total=" + cierre.getTotalCapital() + ".";
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CDAT", "ELIMINAR CIERRE MENSUAL CDAT", descripcion, request);
    }

    private String codigoAgencia(Integer idAgencia) {
        return jdbc.queryForObject(
                "SELECT TRIM(codigo_agencia) FROM general.datos_agencias WHERE id_agencia = ?",
                String.class, idAgencia);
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