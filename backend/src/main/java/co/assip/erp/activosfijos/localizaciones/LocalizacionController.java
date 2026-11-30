package co.assip.erp.activosfijos.localizaciones;

import co.assip.erp.activosfijos.localizaciones.dto.*;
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
@RequestMapping("/activos-fijos/localizaciones")
public class LocalizacionController {

    private static final String PERMISO_VIEW =
            "ACTIVOS_FIJOS_VIEW";

    private static final String PERMISO_EDIT =
            "ACTIVOS_FIJOS_EDIT";

    private final LocalizacionService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    // =========================================================
    // LISTADO
    // =========================================================
    @GetMapping
    public List<LocalizacionListDTO> listar() {

        validarAcceso(PERMISO_VIEW);

        return service.listar();
    }

    // =========================================================
    // FORMULARIO
    // =========================================================
    @GetMapping("/{id}")
    public LocalizacionFormDTO obtener(
            @PathVariable Long id
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.obtener(id);
    }

    // =========================================================
    // CREAR
    // =========================================================
    @PostMapping
    public void crear(
            @RequestBody LocalizacionSaveDTO dto,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        service.crear(dto, idUsuario);

        logEventoService.registrarEvento(
                idUsuario,
                "ACTIVOS FIJOS",
                "CREAR LOCALIZACION",
                descripcion("Localización creada", dto),
                request
        );
    }

    // =========================================================
    // ACTUALIZAR
    // =========================================================
    @PutMapping("/{id}")
    public void actualizar(
            @PathVariable Long id,
            @RequestBody LocalizacionSaveDTO dto,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        service.actualizar(id, dto, idUsuario);

        logEventoService.registrarEvento(
                idUsuario,
                "ACTIVOS FIJOS",
                "MODIFICAR LOCALIZACION",
                descripcion("Localización modificada", dto),
                request
        );
    }

    // =========================================================
    // ELIMINAR
    // =========================================================
    @DeleteMapping("/{id}")
    public void eliminar(
            @PathVariable Long id,
            HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        // Recuperar los datos de negocio antes de eliminar el registro.
        LocalizacionFormDTO anterior = service.obtener(id);
        service.eliminar(id);

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "ACTIVOS FIJOS",
                "ELIMINAR LOCALIZACION",
                "Localización eliminada=" + valor(anterior.getNombre())
                        + " | Agencia=" + valor(anterior.getIdAgencia())
                        + " | Teléfono=" + valor(anterior.getTelefono()),
                request
        );
    }

    // =========================================================
    // DESCRIPCIÓN FUNCIONAL DE AUDITORÍA
    // =========================================================
    private String descripcion(String operacion, LocalizacionSaveDTO dto) {
        return operacion + "=" + valor(dto.getNombre())
                + " | Agencia=" + valor(dto.getIdAgencia())
                + " | Teléfono=" + valor(dto.getTelefono());
    }

    private String valor(Object dato) {
        return dato == null || dato.toString().isBlank()
                ? "NO INFORMADO"
                : dato.toString().trim();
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