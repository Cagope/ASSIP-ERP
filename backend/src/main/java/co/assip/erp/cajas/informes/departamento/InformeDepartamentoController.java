package co.assip.erp.cajas.informes.departamento;

import co.assip.erp.cajas.informes.departamento.dto.InformeDepartamentoRequestDTO;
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
@RequestMapping("/cajas/informes/departamento")
@RequiredArgsConstructor
public class InformeDepartamentoController {
    private static final String PERMISO = "CAJAS_INFORME_DEPARTAMENTO_VIEW";

    private final AccessValidator accessValidator;
    private final UsuarioRepository usuarioRepository;
    private final InformeDepartamentoService service;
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

    @GetMapping("/departamentos")
    public List<Map<String, Object>> departamentos(@RequestParam Integer idAgencia) {
        validarPermiso();
        return service.departamentos(idAgencia);
    }

    @PostMapping("/consultar")
    public Map<String, Object> consultar(@RequestBody InformeDepartamentoRequestDTO filtro, HttpServletRequest request) {
        validarPermiso();
        var resultado = service.consultar(filtro);
        String descripcion = "Agencia=" + resultado.get("agencia")
            + " | Fecha=" + resultado.get("fecha") + " | Caja=" + resultado.get("caja")
            + " | Departamento=" + resultado.get("departamento")
            + " | Movimientos=" + resultado.get("cantidadMovimientos");
        logEventoService.registrarEvento(SecurityUtils.getIdUsuario(), "CAJAS",
            "CONSULTAR INFORME POR DEPARTAMENTO CAJAS", descripcion, request);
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
