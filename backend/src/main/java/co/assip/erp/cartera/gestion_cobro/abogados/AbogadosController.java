package co.assip.erp.cartera.gestion_cobro.abogados;

import co.assip.erp.cartera.gestion_cobro.abogados.dto.*;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuariosroles.UsuarioRolService;
import co.assip.erp.seguridad.rolespermisos.RolPermisoService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/gestion-cobro/abogados")
public class AbogadosController {
    private final AbogadosRepository repository;
    private final AbogadosService service;
    private final UsuarioSesionService sesion;
    private final UsuarioRolService roles;
    private final RolPermisoService permisos;

    private int autorizar() {
        int usuario = sesion.idUsuario();
        boolean autorizado = roles.listarVigentes(usuario).stream().anyMatch(asignacion -> {
            var rol = asignacion.getRol();
            return Boolean.TRUE.equals(rol.getActivo()) && ("ADMIN".equals(rol.getNombreRol())
                || ("JEFE_CARTERA".equals(rol.getNombreRol()) && permisos.rolTienePermiso(rol.getIdRol(), "CARTERA_ABOGADOS_ADMIN")));
        });
        if (!autorizado) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acceso denegado");
        return usuario;
    }

    @GetMapping
    public List<AbogadoResponseDTO> listar() {
        autorizar();
        return repository.listar();
    }

    @GetMapping("/personas")
    public List<AbogadoPersonaDTO> personas(@RequestParam String buscar) {
        autorizar();
        return buscar.trim().length() < 3 ? List.of() : repository.personas(buscar.trim());
    }

    @PostMapping
    public AbogadoResponseDTO crear(@RequestBody AbogadoRequestDTO datos, HttpServletRequest req) {
        return service.guardar(null, datos, autorizar(), req);
    }

    @PutMapping("/{id}")
    public AbogadoResponseDTO editar(@PathVariable int id, @RequestBody AbogadoRequestDTO datos, HttpServletRequest req) {
        return service.guardar(id, datos, autorizar(), req);
    }

    @PostMapping("/{id}/firma")
    public AbogadoResponseDTO firma(@PathVariable int id, @RequestParam("archivo") MultipartFile archivo,
            HttpServletRequest req) throws IOException {
        return service.cargar(id, archivo, autorizar(), req);
    }

    @GetMapping("/{id}/firma")
    public ResponseEntity<byte[]> firma(@PathVariable int id) throws IOException {
        autorizar();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .contentType(MediaType.IMAGE_PNG).body(service.leerFirma(id));
    }
}
