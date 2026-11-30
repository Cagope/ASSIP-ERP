package co.assip.erp.seguridad.informes.actividades_usuarios;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.informes.actividades_usuarios.dto.ActividadUsuarioDTO;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/seguridad/informes/actividades-usuarios")
@RequiredArgsConstructor
public class ActividadUsuarioController {
    private final ActividadUsuarioRepository repository;
    private final ActividadUsuarioExportService exportService;
    private final UsuarioSesionService sesion;
    private final AccessValidator validator;
    private final LogEventoService logEventoService;

    private void autorizar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        validator.validarAcceso(usuario, "USUARIOS_VIEW");
    }

    @GetMapping("/usuarios")
    public List<ActividadUsuarioRepository.UsuarioOpcionDTO> usuarios() {
        autorizar();
        return repository.usuarios();
    }

    @GetMapping
    public List<ActividadUsuarioDTO> consultar(
            @RequestParam Integer idUsuario,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            HttpServletRequest request) {
        autorizar();
        validarFechas(desde, hasta);
        var actividades = repository.consultar(idUsuario, desde, hasta);
        registrar("CONSULTAR ACTIVIDADES DEL USUARIO", idUsuario, desde, hasta,
                actividades.size(), null, request);
        return actividades;
    }

    @GetMapping("/{formato:excel|pdf}")
    public ResponseEntity<byte[]> exportar(
            @PathVariable String formato,
            @RequestParam Integer idUsuario,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            HttpServletRequest request) {
        autorizar();
        validarFechas(desde, hasta);
        var actividades = repository.consultar(idUsuario, desde, hasta);
        byte[] contenido = formato.equals("excel") ? exportService.excel(actividades, desde, hasta)
                : exportService.pdf(actividades, desde, hasta);
        String extension = formato.equals("excel") ? "xlsx" : "pdf";
        String mime = formato.equals("excel")
                ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                : "application/pdf";
        registrar(formato.equals("excel") ? "EXPORTAR ACTIVIDADES DEL USUARIO"
                        : "SOLICITAR IMPRESION ACTIVIDADES DEL USUARIO",
                idUsuario, desde, hasta, actividades.size(),
                formato.equals("excel") ? "EXCEL" : "PDF", request);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=Actividades_Usuario_" + idUsuario + "." + extension)
                .contentType(MediaType.parseMediaType(mime))
                .body(contenido);
    }

    private void registrar(String accion, Integer idUsuario, LocalDate desde,
                           LocalDate hasta, int registros, String formato,
                           HttpServletRequest request) {
        String usuario = repository.usuarios().stream()
                .filter(u -> idUsuario.equals(u.idUsuario()))
                .map(u -> u.username() + (u.nombreCompleto() == null || u.nombreCompleto().isBlank()
                        ? "" : " - " + u.nombreCompleto().trim()))
                .findFirst().orElse("USUARIO NO IDENTIFICADO");
        String descripcion = "Desde=" + desde + " | Hasta=" + hasta
                + " | Usuario=" + usuario + " | Registros=" + registros
                + (formato == null ? "" : " | Formato=" + formato);
        logEventoService.registrarEvento(sesion.idUsuario(), "SEGURIDAD", accion,
                descripcion, request);
    }

    private void validarFechas(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "La fecha inicial no puede ser posterior a la fecha final");
        }
    }
}
