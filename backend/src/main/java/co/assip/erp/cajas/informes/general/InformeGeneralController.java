package co.assip.erp.cajas.informes.general;

import co.assip.erp.cajas.informes.general.dto.InformeGeneralRequestDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cajas/informes/general")
@RequiredArgsConstructor
public class InformeGeneralController {
    private static final String PERMISO = "CAJAS_INFORME_GENERAL_VIEW";

    private final AccessValidator accessValidator;
    private final UsuarioRepository usuarioRepository;
    private final InformeGeneralService service;
    private final LogEventoService logEventoService;

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        validarPermiso();
        return service.agencias();
    }

    @GetMapping("/cajas")
    public List<Map<String, Object>> cajas(@RequestParam Integer idAgencia) {
        validarPermiso();
        return service.cajas(idAgencia);
    }

    @PostMapping("/consultar")
    public Map<String, Object> consultar(@RequestBody InformeGeneralRequestDTO filtro, HttpServletRequest request) {
        validarPermiso();
        var resultado = service.consultar(filtro);
        String descripcion = "Agencia=" + resultado.get("agencia")
            + " | Fecha=" + resultado.get("fecha") + " | Caja=" + resultado.get("caja")
            + " | Movimientos=" + resultado.get("cantidadMovimientos");
        logEventoService.registrarEvento(SecurityUtils.getIdUsuario(), "CAJAS",
            "CONSULTAR INFORME GENERAL CAJAS", descripcion, request);
        return resultado;
    }
    /** Valida el permiso funcional con los roles vigentes del usuario. */
    private void validarPermiso() {
        Integer idUsuario = SecurityUtils.getIdUsuario();
        if (idUsuario == null) {
            throw new SecurityException("No se pudo identificar el usuario autenticado.");
        }

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException(
                        "El usuario autenticado no está activo."
                ));

        accessValidator.validarAcceso(usuario, PERMISO);
    }
}
