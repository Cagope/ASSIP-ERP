
package co.assip.erp.cajas.convenios_recaudo;

import co.assip.erp.cajas.convenios_recaudo.dto.ConvenioRecaudoBusquedaDTO;
import co.assip.erp.cajas.convenios_recaudo.dto.ConvenioRecaudoDTO;
import co.assip.erp.cajas.convenios_recaudo.dto.ConvenioRecaudoRequestDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/cajas/convenios_recaudo")
@RequiredArgsConstructor
public class ConvenioRecaudoController {

    private final ConvenioRecaudoService service;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;

    // =========================================================
    // CONSULTAS - SIN AUDITORÍA FUNCIONAL
    // =========================================================

    @GetMapping
    public List<ConvenioRecaudoDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{idConvenio}")
    public ConvenioRecaudoDTO obtener(
            @PathVariable Long idConvenio
    ) {
        return service.obtener(idConvenio);
    }

    @GetMapping("/buscar-cuentas")
    public ConvenioRecaudoBusquedaDTO buscarCuentasPorDocumento(
            @RequestParam Integer idAgencia,
            @RequestParam String documento
    ) {
        return service.buscarCuentasPorDocumento(
                idAgencia,
                documento
        );
    }

    // =========================================================
    // CREAR CONVENIO
    // =========================================================

    @PostMapping
    public ConvenioRecaudoDTO crear(
            @RequestBody ConvenioRecaudoRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        ConvenioRecaudoDTO convenio =
                service.crear(request);

        registrarAuditoria(
                "CREAR CONVENIO DE RECAUDO",
                convenio,
                httpRequest
        );

        return convenio;
    }

    // =========================================================
    // MODIFICAR CONVENIO
    // =========================================================

    @PutMapping("/{idConvenio}")
    public ConvenioRecaudoDTO actualizar(
            @PathVariable Long idConvenio,
            @RequestBody ConvenioRecaudoRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        ConvenioRecaudoDTO convenio =
                service.actualizar(
                        idConvenio,
                        request
                );

        registrarAuditoria(
                "MODIFICAR CONVENIO DE RECAUDO",
                convenio,
                httpRequest
        );

        return convenio;
    }

    // =========================================================
    // ELIMINAR CONVENIO
    // =========================================================

    @DeleteMapping("/{idConvenio}")
    public void eliminar(
            @PathVariable Long idConvenio,
            HttpServletRequest httpRequest
    ) {

        // Consultar datos antes de eliminar.
        ConvenioRecaudoDTO convenio =
                service.obtener(idConvenio);

        service.eliminar(idConvenio);

        registrarAuditoria(
                "ELIMINAR CONVENIO DE RECAUDO",
                convenio,
                httpRequest
        );
    }

    // =========================================================
    // AUDITORÍA FUNCIONAL
    // =========================================================

    private void registrarAuditoria(
            String accion,
            ConvenioRecaudoDTO convenio,
            HttpServletRequest request
    ) {

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        String descripcion = String.format(
                "Convenio=%s - %s | "
                        + "Agencia=%s | "
                        + "Cuenta=%s-%s | "
                        + "Titular=%s - %s | "
                        + "Estado=%s",
                valor(convenio.getCodigoConvenio()),
                valor(convenio.getNombreConvenio()),
                valor(convenio.getCodigoAgencia()),
                valor(convenio.getCodigoForma()),
                valor(convenio.getCodigoCuenta()),
                valor(convenio.getDocumento()),
                valor(convenio.getNombreTitular()),
                valor(convenio.getEstado())
        );

        logEventoService.registrarEvento(
                idUsuario,
                "CAJAS",
                accion,
                descripcion,
                request
        );
    }

    private String valor(String dato) {
        return dato == null ? "" : dato.trim();
    }
}
