package co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos;

import co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cdat/analisis/dashboard-cdat/vencimientos")
@RequiredArgsConstructor
public class CdatVencimientosController {
    private final CdatVencimientosService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService sesion;
    private final LogEventoService auditoria;

    @PostMapping
    public CdatVencimientosResponseDTO consultar(@RequestBody CdatVencimientosRequestDTO r, HttpServletRequest http) {
        validar();
        var datos = service.consultar(r);
        registrar("CONSULTAR DASHBOARD CDAT VENCIMIENTOS", datos, http);
        return datos;
    }

    @PostMapping("/excel")
    public ResponseEntity<byte[]> exportar(@RequestBody CdatVencimientosRequestDTO r, HttpServletRequest http)
            throws java.io.IOException {
        validar();
        var resultado = service.exportar(r);
        registrar("EXPORTAR DASHBOARD CDAT VENCIMIENTOS EXCEL", resultado.datos(), http);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=cdat_vencimientos_"
                        + resultado.datos().fechaCorte() + ".xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(resultado.archivo());
    }

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "CDAT_DASHBOARD_VIEW");
    }

    private void registrar(String accion, CdatVencimientosResponseDTO datos, HttpServletRequest http) {
        auditoria.registrarEvento(sesion.idUsuario(), "CDAT", accion,
                "Agencia=" + datos.agencia() + " | Corte=" + datos.fechaCorte()
                        + " | Fuente=" + datos.fuente() + " | CDAT=" + datos.resumen().cantidad(), http);
    }
}
