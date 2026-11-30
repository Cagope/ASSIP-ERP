package co.assip.erp.nomina.empleados;

import co.assip.erp.nomina.empleados.dto.EmpleadoDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/nomina/empleados")
@RequiredArgsConstructor
public class EmpleadoController {

    private final EmpleadoService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    // ============================================================
    // LISTAR
    // ============================================================
    @GetMapping
    public ResponseEntity<List<EmpleadoDTO>> listar() {

        validarAcceso("NOMINA_VIEW");

        return ResponseEntity.ok(
                service.listar()
        );
    }

    // ============================================================
    // OBTENER
    // ============================================================
    @GetMapping("/{id}")
    public ResponseEntity<EmpleadoDTO> obtener(
            @PathVariable Integer id
    ) {

        validarAcceso("NOMINA_VIEW");

        return ResponseEntity.ok(
                service.obtener(id)
        );
    }

    // ============================================================
    // CREAR
    // ============================================================
    @PostMapping
    @Transactional
    public ResponseEntity<Integer> crear(
            @RequestBody EmpleadoDTO dto,
            HttpServletRequest request
    ) {

        validarAcceso("NOMINA_EMPLEADOS_EDIT");

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        Integer id =
                service.crear(
                        dto,
                        idUsuario
                );

        registrar("CREAR EMPLEADO", service.obtener(id), request);

        return ResponseEntity.ok(id);
    }

    // ============================================================
    // ACTUALIZAR
    // ============================================================
    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> actualizar(
            @PathVariable Integer id,
            @RequestBody EmpleadoDTO dto,
            HttpServletRequest request
    ) {

        validarAcceso("NOMINA_EMPLEADOS_EDIT");

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        service.actualizar(
                id,
                dto,
                idUsuario
        );

        registrar("MODIFICAR EMPLEADO", service.obtener(id), request);

        return ResponseEntity.ok().build();
    }

    // ============================================================
    // ELIMINAR
    // ============================================================
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id,
            HttpServletRequest request
    ) {

        validarAcceso("NOMINA_EMPLEADOS_EDIT");

        EmpleadoDTO anterior = service.obtener(id);
        service.eliminar(id);
        registrar("ELIMINAR EMPLEADO", anterior, request);

        return ResponseEntity.ok().build();
    }

    // ============================================================
    // AUTORIZACIÓN
    // ============================================================
    private void registrar(String accion, EmpleadoDTO dto, HttpServletRequest request) {
        String nombre = String.join(" ",
                valorNombre(dto.getNombres()),
                valorNombre(dto.getPrimerApellido()),
                valorNombre(dto.getSegundoApellido())).trim().replaceAll(" +", " ");

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "NOMINA",
                accion,
                "Documento=" + dto.getDocumento()
                        + " | Empleado=" + nombre
                        + " | Agencia=" + dto.getIdAgencia()
                        + " | Estado=" + (Boolean.TRUE.equals(dto.getActivo()) ? "ACTIVO" : "INACTIVO"),
                request
        );
    }

    private String valorNombre(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private void validarAcceso(
            String permiso
    ) {

        Usuario usuarioActual =
                new Usuario();

        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                permiso
        );
    }
}