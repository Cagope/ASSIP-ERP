package co.assip.erp.activosfijos.bloques;

import co.assip.erp.activosfijos.bloques.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/activos-fijos/bloques")
public class BloqueController {

    private static final String PERMISO_VIEW =
            "ACTIVOS_FIJOS_VIEW";

    private static final String PERMISO_EDIT =
            "ACTIVOS_FIJOS_EDIT";

    private final BloqueService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping
    public List<BloqueListDTO> listar() {

        validarAcceso(PERMISO_VIEW);

        return service.listar();
    }

    @GetMapping("/{id}")
    public BloqueFormDTO obtener(
            @PathVariable Integer id
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.obtener(id);
    }

    @PostMapping
    public void crear(
            @RequestBody BloqueSaveDTO dto,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        service.crear(dto, idUsuario);

        logEventoService.registrarEvento(
                idUsuario,
                "ACTIVOS FIJOS",
                "CREAR BLOQUE",
                descripcionBloque("Bloque creado", dto),
                request
        );
    }

    @PutMapping("/{id}")
    public void actualizar(
            @PathVariable Integer id,
            @RequestBody BloqueSaveDTO dto,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        service.actualizar(id, dto, idUsuario);

        logEventoService.registrarEvento(
                idUsuario,
                "ACTIVOS FIJOS",
                "MODIFICAR BLOQUE",
                descripcionBloque("Bloque modificado", dto),
                request
        );
    }

    @DeleteMapping("/{id}")
    public void eliminar(
            @PathVariable Integer id,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        BloqueFormDTO anterior = service.obtener(id);
        service.eliminar(id);

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "ACTIVOS FIJOS",
                "ELIMINAR BLOQUE",
                "Bloque eliminado=" + anterior.getNombreBloque()
                        + " | Código=" + anterior.getCodigoBloque()
                        + " | Meses depreciación=" + anterior.getMesesDepreciacionDefecto(),
                request
        );
    }

    private String descripcionBloque(String accion, BloqueSaveDTO dto) {
        return accion + "=" + dto.getNombreBloque()
                + " | Código=" + dto.getCodigoBloque()
                + " | Meses depreciación=" + dto.getMesesDepreciacionDefecto();
    }

    // =========================================================
    // SEGURIDAD
    // =========================================================
    private void validarAcceso(String permiso) {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                permiso
        );
    }
}