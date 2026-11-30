package co.assip.erp.depositos.cierre_mensual_depositos;

import co.assip.erp.depositos.cierre_mensual_depositos.dto.CierreMensualDepositosApplyResponseDTO;
import co.assip.erp.depositos.cierre_mensual_depositos.dto.CierreMensualDepositosPreviewDTO;
import co.assip.erp.depositos.cierre_mensual_depositos.dto.CierreMensualDepositosRequestDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/depositos/cierre-mensual-depositos")
@RequiredArgsConstructor
public class CierreMensualDepositosController {

    private static final String PERMISO_EXECUTE =
            "DEPOSITOS_CIERRE_MENSUAL_EXECUTE";

    private final CierreMensualDepositosService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;


    // =========================================================
    // PREVIEW
    //
    // No persiste información.
    // Calcula el cierre para toda la entidad.
    // =========================================================

    @PostMapping("/preview")
    public CierreMensualDepositosPreviewDTO preview(
            @RequestBody CierreMensualDepositosRequestDTO request
    ) {

        validarAcceso();

        return service.preview(
                request
        );
    }


    // =========================================================
    // GENERAR FOTOGRAFÍA
    //
    // Genera una sola fotografía mensual para toda la entidad.
    //
    // Estado resultante:
    // P = En proceso / fotografía abierta
    // =========================================================

    @PostMapping("/generar")
    public CierreMensualDepositosApplyResponseDTO generar(
            @RequestBody CierreMensualDepositosRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        CierreMensualDepositosApplyResponseDTO resultado = service.generar(request);
        registrarAuditoria("GENERAR FOTOGRAFIA MENSUAL DE DEPOSITOS",
                "fecha corte=" + request.getFechaCierre()
                        + "; id cierre=" + resultado.getIdCierreMensual()
                        + "; mensaje=" + resultado.getMensaje(), httpRequest);
        return resultado;
    }


    // =========================================================
    // REGENERAR FOTOGRAFÍA
    //
    // Solamente estado P.
    // Conserva id_cierre_mensual.
    // Incluye nuevamente todas las agencias.
    // =========================================================

    @PostMapping("/{idCierre}/regenerar")
    public CierreMensualDepositosApplyResponseDTO regenerar(
            @PathVariable Long idCierre,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        CierreMensualDepositosApplyResponseDTO resultado = service.regenerar(idCierre);
        registrarAuditoria("REGENERAR FOTOGRAFIA MENSUAL DE DEPOSITOS",
                "id cierre solicitado=" + idCierre
                        + "; id cierre=" + resultado.getIdCierreMensual()
                        + "; mensaje=" + resultado.getMensaje(), httpRequest);
        return resultado;
    }


    // =========================================================
    // CERRAR FOTOGRAFÍA EN FIRME
    //
    // P -> C
    //
    // No recalcula.
    // =========================================================

    @PostMapping("/{idCierre}/cerrar")
    public CierreMensualDepositosApplyResponseDTO cerrarFotografia(
            @PathVariable Long idCierre,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        CierreMensualDepositosApplyResponseDTO resultado = service.cerrarFotografia(idCierre);
        registrarAuditoria("CERRAR FOTOGRAFIA MENSUAL DE DEPOSITOS",
                "id cierre solicitado=" + idCierre
                        + "; id cierre=" + resultado.getIdCierreMensual()
                        + "; mensaje=" + resultado.getMensaje(), httpRequest);
        return resultado;
    }


    // =========================================================
    // LISTAR CIERRES
    // =========================================================

    @GetMapping
    public List<CierreMensualDepositosPreviewDTO> listar() {

        validarAcceso();

        return service.listar();
    }


    // =========================================================
    // OBTENER CIERRE POR ID
    // =========================================================

    @GetMapping("/{idCierre}")
    public CierreMensualDepositosPreviewDTO obtenerPorId(
            @PathVariable Long idCierre
    ) {

        validarAcceso();

        return service.obtenerPorId(
                idCierre
        );
    }


    // =========================================================
    // ELIMINAR PRECIERRE
    //
    // Solamente estado P.
    // =========================================================

    @DeleteMapping("/{idCierre}")
    public void eliminar(
            @PathVariable Long idCierre,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        service.eliminar(idCierre);
        registrarAuditoria("ELIMINAR PRECIERRE MENSUAL DE DEPOSITOS",
                "id cierre eliminado=" + idCierre, httpRequest);
    }


    // =========================================================
    // SEGURIDAD
    // =========================================================

    // Auditoría institucional: cierre consolidado de todas las agencias.
    private void registrarAuditoria(String accion, String detalle, HttpServletRequest request) {
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                accion,
                detalle + "; alcance=todas las agencias",
                request
        );
    }

    private void validarAcceso() {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO_EXECUTE
        );
    }
}