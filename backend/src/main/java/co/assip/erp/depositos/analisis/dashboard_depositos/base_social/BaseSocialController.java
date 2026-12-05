package co.assip.erp.depositos.analisis.dashboard_depositos.base_social;

import co.assip.erp.depositos.analisis.dashboard_depositos.base_social.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/analisis/dashboard-depositos/base-social")
@RequiredArgsConstructor
public class BaseSocialController {
    private final BaseSocialService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService sesion;
    private final LogEventoService auditoria;

    @PostMapping
    public BaseSocialResponseDTO consultar(@RequestBody BaseSocialRequestDTO request,
                                            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(request);
        registrar("CONSULTAR BASE SOCIAL", resultado, http);
        return resultado;
    }

    @PostMapping("/excel")
    public ResponseEntity<byte[]> exportar(@RequestBody BaseSocialRequestDTO request,
                                            HttpServletRequest http) throws java.io.IOException {
        validar();
        var resultado = service.exportar(request);
        registrar("EXPORTAR BASE SOCIAL EXCEL", resultado.resumen(), http);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=base_social_"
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

    private void registrar(String accion, BaseSocialResponseDTO r, HttpServletRequest http) {
        auditoria.registrarEvento(sesion.idUsuario(), "DEPOSITOS", accion,
                "Agencias=" + r.agencia() + " | Modalidad=" + r.modalidad()
                        + " | Desde=" + r.fechaInicial() + " | Hasta=" + r.fechaFinal()
                        + " | Asociados=" + r.cierre().asociados(), http);
    }
}
