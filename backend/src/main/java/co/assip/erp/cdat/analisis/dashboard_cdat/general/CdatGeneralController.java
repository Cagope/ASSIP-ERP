package co.assip.erp.cdat.analisis.dashboard_cdat.general;

import co.assip.erp.cdat.analisis.dashboard_cdat.general.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cdat/analisis/dashboard-cdat/general")
@RequiredArgsConstructor
public class CdatGeneralController {
    private final CdatGeneralService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService sesion;
    private final LogEventoService auditoria;

    @PostMapping
    public CdatGeneralResponseDTO consultar(@RequestBody CdatGeneralRequestDTO r, HttpServletRequest http) {
        validar();
        var datos = service.consultar(r);
        registrar("CONSULTAR DASHBOARD CDAT GENERAL", datos, http);
        return datos;
    }

    @PostMapping("/excel")
    public ResponseEntity<byte[]> exportar(@RequestBody CdatGeneralRequestDTO r, HttpServletRequest http)
            throws java.io.IOException {
        validar();
        var resultado = service.exportar(r);
        registrar("EXPORTAR DASHBOARD CDAT GENERAL EXCEL", resultado.datos(), http);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=cdat_general_"
                        + resultado.datos().fechaCorte() + ".xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(resultado.archivo());
    }

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "CDAT_DASHBOARD_VIEW");
    }

    private void registrar(String accion, CdatGeneralResponseDTO datos, HttpServletRequest http) {
        auditoria.registrarEvento(sesion.idUsuario(), "CDAT", accion,
                "Agencia=" + datos.agencia() + " | Corte=" + datos.fechaCorte()
                        + " | Fuente=" + datos.fuente() + " | CDAT=" + datos.resumen().cantidad(), http);
    }
}
