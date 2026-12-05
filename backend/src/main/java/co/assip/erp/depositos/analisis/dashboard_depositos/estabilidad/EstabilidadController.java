package co.assip.erp.depositos.analisis.dashboard_depositos.estabilidad;

import co.assip.erp.depositos.analisis.dashboard_depositos.estabilidad.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/analisis/dashboard-depositos/estabilidad")
@RequiredArgsConstructor
public class EstabilidadController {
    private final EstabilidadService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService sesion;
    private final LogEventoService auditoria;

    @PostMapping
    public EstabilidadResponseDTO consultar(@RequestBody EstabilidadRequestDTO request,
                                            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(request);
        registrar("CONSULTAR ESTABILIDAD CAPTACIONES", resultado, http);
        return resultado;
    }

    @PostMapping("/excel")
    public ResponseEntity<byte[]> exportar(@RequestBody EstabilidadRequestDTO request,
                                            HttpServletRequest http) throws java.io.IOException {
        validar();
        var resultado = service.exportar(request);
        registrar("EXPORTAR ESTABILIDAD CAPTACIONES EXCEL", resultado.resumen(), http);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=estabilidad_"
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

    private void registrar(String accion, EstabilidadResponseDTO r, HttpServletRequest http) {
        auditoria.registrarEvento(sesion.idUsuario(), "DEPOSITOS", accion,
                "Agencias=" + r.agencia() + " | Forma=" + r.codigoForma()
                        + " | Desde=" + r.fechaInicial() + " | Hasta=" + r.fechaFinal()
                       , http);
    }
}
