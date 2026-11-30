package co.assip.erp.depositos.informes.gmf_semanal;

import co.assip.erp.depositos.informes.gmf_semanal.dto.GmfSemanalRequestDTO;
import co.assip.erp.depositos.informes.gmf_semanal.dto.GmfSemanalResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/depositos/informes/gmf-semanal")
@RequiredArgsConstructor
public class GmfSemanalController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final GmfSemanalService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @PostMapping
    public ResponseEntity<GmfSemanalResponseDTO> consultar(
            @RequestBody GmfSemanalRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        GmfSemanalResponseDTO response =
                service.consultar(request);

        String agencia = request.getIdAgencia() == null || request.getIdAgencia() == 0
                ? "TODAS" : String.format("%02d", request.getIdAgencia());
        String forma = request.getCodigoForma() == null
                || request.getCodigoForma().isBlank()
                || "0".equals(request.getCodigoForma().trim())
                ? "TODAS" : request.getCodigoForma().trim();
        int registros = response.getItems() == null ? 0 : response.getItems().size();
        String accion = "CONSULTAR GMF SEMANAL";
        String descripcion = accion
                + ": fecha inicial=" + request.getFechaInicial()
                + "; fecha final=" + request.getFechaFinal()
                + "; semana=" + request.getNumeroSemana()
                + "; agencia=" + agencia
                + "; forma de ahorro=" + forma
                + "; registros devueltos=" + registros + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                accion,
                descripcion,
                httpRequest
        );

        return ResponseEntity.ok(response);
    }

    private void validarAcceso() {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO_VIEW
        );
    }
}