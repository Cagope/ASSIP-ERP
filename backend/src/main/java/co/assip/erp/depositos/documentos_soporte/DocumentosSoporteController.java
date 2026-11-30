package co.assip.erp.depositos.documentos_soporte;

import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteBusquedaDTO;
import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteCuentaDTO;
import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteFormDTO;
import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteGuardarDTO;
import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteHistoricoDTO;
import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import co.assip.erp.seguridad.auditoria.LogEventoService;

import java.util.List;

@RestController
@RequestMapping("/depositos/documentos-soporte")
@RequiredArgsConstructor
public class DocumentosSoporteController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_DOCUMENTOS_SOPORTE_VIEW";

    private static final String PERMISO_EDIT =
            "DEPOSITOS_DOCUMENTOS_SOPORTE_EDIT";

    private final DocumentosSoporteService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @PostMapping("/buscar-cuentas")
    public List<DocumentosSoporteCuentaDTO> buscarCuentas(
            @RequestBody DocumentosSoporteBusquedaDTO filtros
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.buscarCuentas(filtros);
    }

    @GetMapping("/activo/{idCuentaAhorro}")
    public DocumentosSoporteFormDTO obtenerDocumentoActivo(
            @PathVariable Integer idCuentaAhorro
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.obtenerDocumentoActivo(idCuentaAhorro);
    }

    @GetMapping("/historico/{idCuentaAhorro}")
    public List<DocumentosSoporteHistoricoDTO> obtenerHistorico(
            @PathVariable Integer idCuentaAhorro
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.obtenerHistorico(idCuentaAhorro);
    }

    @PostMapping("/guardar")
    @Transactional
    public DocumentosSoporteResponseDTO guardar(
            @RequestBody DocumentosSoporteGuardarDTO dto,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        DocumentosSoporteResponseDTO respuesta = service.guardar(dto);
        if (respuesta.isSuccess()) {
            DocumentosSoporteCuentaDTO cuenta = service.datosCuenta(dto.getIdCuentaAhorro());
            String accion = dto.getAccion().trim().toUpperCase(java.util.Locale.ROOT);
            String accionAuditoria = switch (accion) {
                case "INCLUIR" -> "INCLUIR DOCUMENTO SOPORTE";
                case "CAMBIAR" -> "CAMBIAR DOCUMENTO SOPORTE";
                case "INACTIVAR" -> "INACTIVAR DOCUMENTO SOPORTE";
                case "PERDIDO" -> "REPORTAR DOCUMENTO SOPORTE PERDIDO";
                case "ROBADO" -> "REPORTAR DOCUMENTO SOPORTE ROBADO";
                default -> throw new IllegalStateException("Acción no válida");
            };
            Integer agencia = service.agenciaCuenta(dto.getIdCuentaAhorro());
            String descripcion = accionAuditoria
                    + " en cuenta " + (cuenta != null ? cuenta.getCodigoCuenta().trim() : "NO DISPONIBLE")
                    + ", forma " + (cuenta != null ? cuenta.getNombreForma() : "NO DISPONIBLE")
                    + ", agencia " + agencia
                    + ", titular documento " + (cuenta != null ? cuenta.getDocumento() : "NO DISPONIBLE")
                    + ", documento soporte ID " + respuesta.getIdDocumentoSoporte() + ".";
            logEventoService.registrarEvento(
                    usuarioSesionService.idUsuario(), "DEPOSITOS", accionAuditoria, descripcion, request);
        }
        return respuesta;
    }

    private void validarAcceso(String permiso) {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(usuarioSesionService.idUsuario());

        accessValidator.validarAcceso(usuarioActual, permiso);
    }
}