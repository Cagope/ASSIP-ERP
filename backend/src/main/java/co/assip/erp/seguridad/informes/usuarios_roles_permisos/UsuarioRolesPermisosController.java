
package co.assip.erp.seguridad.informes.usuarios_roles_permisos;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.informes.usuarios_roles_permisos.dto.UsuarioRolesPermisosDTO;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;

import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * API REST del informe Usuarios, Roles y Permisos.
 *
 * Permite consultar usuarios, asignaciones de roles,
 * permisos configurados y permisos efectivos.
 *
 * Todas las operaciones son de solo lectura.
 */
@RestController
@RequestMapping("/seguridad/informes/usuarios-roles-permisos")
@RequiredArgsConstructor
public class UsuarioRolesPermisosController {

    private static final String PERMISO_CONSULTA = "USUARIOS_VIEW";

    private static final DateTimeFormatter FORMATO_ARCHIVO =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final UsuarioRolesPermisosService informeService;
    private final UsuarioRolesPermisosExcelService excelService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final UsuarioRolesPermisosPdfService pdfService;
    private final LogEventoService logEventoService;

    /**
     * Consulta el informe completo.
     *
     * Incluye usuarios sin roles y asignaciones históricas.
     */
    @GetMapping
    public ResponseEntity<List<UsuarioRolesPermisosDTO>> consultar(HttpServletRequest request) {

        validarAcceso();

        List<UsuarioRolesPermisosDTO> usuarios = informeService.consultarInforme();
        registrar("CONSULTAR INFORME USUARIOS ROLES Y PERMISOS", resumen(usuarios), request);
        return ResponseEntity.ok(usuarios);
    }

    /**
     * Consulta los roles y permisos de un usuario específico.
     */
    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<UsuarioRolesPermisosDTO> consultarPorUsuario(
            @PathVariable Integer idUsuario,
            HttpServletRequest request
    ) {

        validarAcceso();

        UsuarioRolesPermisosDTO usuario = informeService.consultarPorUsuario(idUsuario);
        registrar("CONSULTAR ROLES Y PERMISOS DEL USUARIO",
                "Usuario=" + usuario.getUsername()
                        + " | Funcionario=" + usuario.getNombreCompleto()
                        + " | Roles asignados=" + usuario.getRoles().size()
                        + " | Permisos efectivos=" + usuario.getPermisosEfectivos().size(), request);
        return ResponseEntity.ok(usuario);
    }

    /**
     * Exporta el informe completo a Excel.
     *
     * Contiene:
     * - Resumen de usuarios.
     * - Detalle de roles y permisos.
     * - Asignaciones históricas.
     * - Indicadores de acceso efectivo.
     */
    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportarExcel(HttpServletRequest request) {

        validarAcceso();

        List<UsuarioRolesPermisosDTO> usuarios =
                informeService.consultarInforme();

        byte[] contenido = excelService.generar(usuarios);

        String nombreArchivo =
                "Usuarios_Roles_Permisos_"
                        + LocalDateTime.now().format(FORMATO_ARCHIVO)
                        + ".xlsx";

        registrar("EXPORTAR INFORME USUARIOS ROLES Y PERMISOS",
                resumen(usuarios) + " | Formato=EXCEL", request);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + "\""
                )
                .contentType(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument."
                                        + "spreadsheetml.sheet"
                        )
                )
                .contentLength(contenido.length)
                .body(contenido);
    }

    /**
     * Exporta el informe institucional a PDF.
     *
     * Incluye resumen general, roles, permisos
     * y asignaciones históricas.
     *
     * Requiere USUARIOS_VIEW.
     */
    @GetMapping("/pdf")
    public ResponseEntity<byte[]> exportarPdf(HttpServletRequest request) {

        validarAcceso();

        List<UsuarioRolesPermisosDTO> usuarios =
                informeService.consultarInforme();

        byte[] contenido = pdfService.generar(usuarios);

        String nombreArchivo =
                "Usuarios_Roles_Permisos_"
                        + LocalDateTime.now().format(FORMATO_ARCHIVO)
                        + ".pdf";

        registrar("SOLICITAR IMPRESION USUARIOS ROLES Y PERMISOS",
                resumen(usuarios) + " | Formato=PDF", request);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + "\""
                )
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(contenido.length)
                .body(contenido);
    }

    /**
     * Valida el permiso funcional del usuario autenticado.
     *
     * Utiliza la sesión JWT y el validador central
     * de autorización existente en el ERP.
     */
    private void validarAcceso() {

        Integer idUsuario = usuarioSesionService.idUsuario();

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(idUsuario);

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO_CONSULTA
        );
    }
    private String resumen(List<UsuarioRolesPermisosDTO> usuarios) {
        long vigentes = usuarios.stream()
                .filter(u -> Boolean.TRUE.equals(u.getAccesoUsuarioVigente()))
                .count();
        return "Usuarios=" + usuarios.size() + " | Vigentes=" + vigentes
                + " | No vigentes=" + (usuarios.size() - vigentes);
    }

    private void registrar(String accion, String descripcion, HttpServletRequest request) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),
                "SEGURIDAD", accion, descripcion, request);
    }
}
