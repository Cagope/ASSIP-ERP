package co.assip.erp.tesoreria.sobrantes_faltantes;

import co.assip.erp.tesoreria.sobrantes_faltantes.dto.AjusteRequest;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/tesoreria/sobrantes-faltantes")
@RequiredArgsConstructor
public class SobrantesFaltantesController {
    private final SobrantesFaltantesService service;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService auditoria;

    @GetMapping("/cajas")
    public List<SobrantesFaltantesRepository.CajaTrasladoAbierta> cajas(
            @RequestParam Integer idAgencia,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaContable) {
        acceso("TESORERIA_SOBRANTES_FALTANTES_VIEW");
        return service.cajas(idAgencia, fechaContable);
    }

    @PostMapping("/preview-contable")
    public SobrantesFaltantesService.Resultado preview(@RequestBody AjusteRequest r) {
        acceso("TESORERIA_SOBRANTES_FALTANTES_EXECUTE");
        return service.preview(r);
    }

    @PostMapping("/aplicar")
    public SobrantesFaltantesService.Resultado aplicar(@RequestBody AjusteRequest r,
                                                       HttpServletRequest request) {
        acceso("TESORERIA_SOBRANTES_FALTANTES_EXECUTE");
        var resultado = service.aplicar(r);
        auditoria.registrarEvento(
                sesion.idUsuario(),
                "TESORERIA",
                r.tipo().name() + " DE CAJA",
                resultado.descripcionAuditoria(),
                request
        );
        return resultado;
    }

    private void acceso(String permiso) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, permiso);
    }
}
