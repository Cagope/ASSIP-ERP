package co.assip.erp.hojavida.impresiones;

import co.assip.erp.hojavida.datos_personales.DatosPersonales;
import co.assip.erp.hojavida.datos_personales.DatosPersonalesRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.permisos.PermisoService;
import co.assip.erp.seguridad.rolespermisos.RolPermisoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuariosroles.UsuarioRolService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/hoja-vida/impresiones/auditoria")
@RequiredArgsConstructor
public class ImpresionFormatosAuditoriaController {

    private final UsuarioSesionService sesion;
    private final UsuarioRolService usuarioRolService;
    private final RolPermisoService rolPermisoService;
    private final PermisoService permisoService;
    private final DatosPersonalesRepository personas;
    private final LogEventoService logEventoService;

    private static final Map<String, String> FORMATOS = Map.of(
            "AFILIACION", "FORMULARIO AFILIACIÓN",
            "TRATAMIENTO_DATOS", "TRATAMIENTO DATOS PERSONALES",
            "ORIGEN_FONDOS", "DECLARACIÓN ORIGEN DE FONDOS",
            "EXONERACION_GMF", "CARTA EXONERACIÓN GMF",
            "ACTUALIZACION_DATOS", "ACTUALIZACIÓN DATOS"
    );

    public record Solicitud(Integer idDatosPersonal, String formato) {}

    @PostMapping("/solicitud")
    @Transactional
    public ResponseEntity<Void> registrar(
            @RequestBody Solicitud solicitud,
            HttpServletRequest request
    ) {
        Integer idUsuario = sesion.idUsuario();
        boolean autorizado = sesion.tieneAccesoTotal()
                || (Boolean.TRUE.equals(permisoService
                        .buscarPorCodigo("HOJAVIDA_FORMATOS_GENERATE").getActivo())
                    && usuarioRolService.listarVigentes(idUsuario).stream()
                        .anyMatch(asignacion -> rolPermisoService.rolTienePermiso(
                                asignacion.getRol().getIdRol(),
                                "HOJAVIDA_FORMATOS_GENERATE")));
        if (!autorizado) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sin permiso para imprimir formatos");
        }
        if (solicitud == null || solicitud.idDatosPersonal() == null
                || solicitud.formato() == null || !FORMATOS.containsKey(solicitud.formato())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solicitud de impresión inválida");
        }
        DatosPersonales persona = personas.findById(solicitud.idDatosPersonal())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Asociado no encontrado"));
        String nombre = String.join(" ",
                persona.getNombres(), persona.getPrimerApellido(),
                persona.getSegundoApellido() == null ? "" : persona.getSegundoApellido()).trim();
        String formato = FORMATOS.get(solicitud.formato());
        logEventoService.registrarEvento(
                idUsuario,
                "HOJA_VIDA",
                "SOLICITAR IMPRESIÓN " + formato,
                "Solicitó impresión de " + formato + " del titular " + nombre
                        + ", documento " + persona.getDocumento() + ".",
                request
        );
        return ResponseEntity.noContent().build();
    }
}
