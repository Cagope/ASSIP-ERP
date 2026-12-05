package co.assip.erp.cdat.analisis.dashboard_cdat.costo_financiero;

import co.assip.erp.cdat.analisis.dashboard_cdat.costo_financiero.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cdat/analisis/dashboard-cdat/costo-financiero")
@RequiredArgsConstructor
public class CdatCostoController {
    private final CdatCostoService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService sesion;
    private final LogEventoService auditoria;

    @PostMapping
    public CdatCostoResponseDTO consultar(@RequestBody CdatCostoRequestDTO r, HttpServletRequest http) {
        validar();
        var datos = service.consultar(r);
        registrar("CONSULTAR DASHBOARD CDAT COSTO FINANCIERO", datos, http);
        return datos;
    }

    @PostMapping("/excel")
    public ResponseEntity<byte[]> exportar(@RequestBody CdatCostoRequestDTO r, HttpServletRequest http)
            throws java.io.IOException {
        validar();
        var resultado = service.exportar(r);
        registrar("EXPORTAR DASHBOARD CDAT COSTO FINANCIERO EXCEL", resultado.datos(), http);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=cdat_costo_"
                        + resultado.datos().fechaCorte() + ".xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(resultado.archivo());
    }

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "CDAT_DASHBOARD_VIEW");
    }

    private void registrar(String accion, CdatCostoResponseDTO datos, HttpServletRequest http) {
        auditoria.registrarEvento(sesion.idUsuario(), "CDAT", accion,
                "Agencia=" + datos.agencia() + " | Corte=" + datos.fechaCorte()
                        + " | Fuente=" + "CIERRES Y MOVIMIENTOS" + " | CDAT=" + datos.periodos().size(), http);
    }
}
