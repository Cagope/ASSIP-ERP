package co.assip.erp.depositos.analisis.dashboard_depositos.costo_financiero;

import co.assip.erp.depositos.analisis.dashboard_depositos.costo_financiero.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/analisis/dashboard-depositos/costo-financiero")
@RequiredArgsConstructor
public class CostoFinancieroController {
    private final CostoFinancieroService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService sesion;
    private final LogEventoService auditoria;

    @PostMapping
    public CostoFinancieroResponseDTO consultar(@RequestBody CostoFinancieroRequestDTO request,
                                            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(request);
        registrar("CONSULTAR COSTO FINANCIERO CAPTACIONES", resultado, http);
        return resultado;
    }

    @PostMapping("/excel")
    public ResponseEntity<byte[]> exportar(@RequestBody CostoFinancieroRequestDTO request,
                                            HttpServletRequest http) throws java.io.IOException {
        validar();
        var resultado = service.exportar(request);
        registrar("EXPORTAR COSTO FINANCIERO CAPTACIONES EXCEL", resultado.resumen(), http);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=costo_financiero_"
                        + resultado.resumen().fechaFinal() + ".xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(resultado.archivo());
    }

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "DEPOSITOS_DASHBOARD_VIEW");
    }

    private void registrar(String accion, CostoFinancieroResponseDTO r, HttpServletRequest http) {
        auditoria.registrarEvento(sesion.idUsuario(), "DEPOSITOS", accion,
                "Agencias=" + r.agencia() + " | Forma=" + r.codigoForma()
                        + " | Desde=" + r.fechaInicial() + " | Hasta=" + r.fechaFinal()
                       , http);
    }
}
