package co.assip.erp.depositos.informes.documentos_soporte;

import co.assip.erp.depositos.informes.documentos_soporte.dto.DocumentoSoporteResumenAgenciaFormaDTO;
import co.assip.erp.depositos.informes.documentos_soporte.dto.DocumentosSoporteInformeRequestDTO;
import co.assip.erp.depositos.informes.documentos_soporte.dto.DocumentosSoporteInformeResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/depositos/informes/documentos-soporte")
@RequiredArgsConstructor
public class DocumentosSoporteInformeController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final DocumentosSoporteInformeService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping("/tipos-soporte")
    public List<Map<String, Object>> tiposSoporte() {
        validarAcceso();
        return service.tiposSoporte();
    }

    @PostMapping
    public DocumentosSoporteInformeResponseDTO consultar(
            @RequestBody DocumentosSoporteInformeRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        DocumentosSoporteInformeResponseDTO respuesta = service.consultar(request);

        int registros = respuesta.getItems() == null
                ? 0 : respuesta.getItems().size();

        String agencia = request.getAgencia() == null
                || request.getAgencia().isBlank()
                || "0".equals(request.getAgencia().trim())
                ? "TODAS" : request.getAgencia().trim();

        String accion = "CONSULTAR DOCUMENTOS SOPORTE";
        String descripcion = accion
                + ": fecha inicial=" + request.getFechaDesde()
                + "; fecha final=" + request.getFechaHasta()
                + "; agencia=" + agencia
                + "; tipo soporte=" + service.descripcionTipo(request.getTipoSoporte())
                + "; registros devueltos=" + registros + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                accion,
                descripcion,
                httpRequest
        );

        return respuesta;
    }

    @PostMapping("/resumen-agencia-forma")
    public List<DocumentoSoporteResumenAgenciaFormaDTO> resumenPorAgenciaForma(
            @RequestBody DocumentosSoporteInformeRequestDTO request
    ) {

        validarAcceso();

        return service.resumenPorAgenciaForma(request);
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