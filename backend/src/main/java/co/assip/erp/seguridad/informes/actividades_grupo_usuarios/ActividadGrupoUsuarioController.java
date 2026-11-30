package co.assip.erp.seguridad.informes.actividades_grupo_usuarios;

import co.assip.erp.seguridad.informes.actividades_grupo_usuarios.dto.ActividadGrupoUsuarioDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/seguridad/informes/actividades-grupo-usuarios")
@RequiredArgsConstructor
public class ActividadGrupoUsuarioController {
    private final ActividadGrupoUsuarioRepository repository;
    private final ActividadGrupoUsuarioExportService exportService;
    private final UsuarioSesionService sesion;
    private final AccessValidator validator;
    private final LogEventoService logEventoService;

    private void autorizar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        validator.validarAcceso(usuario, "USUARIOS_VIEW");
    }

    @GetMapping("/usuarios")
    public List<ActividadGrupoUsuarioRepository.UsuarioOpcionDTO> usuarios() {
        autorizar();
        return repository.usuarios();
    }

    @GetMapping
    public List<ActividadGrupoUsuarioDTO> consultar(
            @RequestParam List<Integer> idsUsuarios,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            HttpServletRequest request) {
        autorizar();
        validarUsuarios(idsUsuarios);
        validarFechas(desde, hasta);
        var actividades = repository.consultar(idsUsuarios, desde, hasta);
        logEventoService.registrarEvento(sesion.idUsuario(), "SEGURIDAD",
                "CONSULTAR ACTIVIDADES POR GRUPO DE USUARIOS",
                descripcion(idsUsuarios, desde, hasta, actividades.size()), request);
        return actividades;
    }

    @GetMapping("/{formato:excel|pdf}")
    public ResponseEntity<byte[]> exportar(
            @PathVariable String formato,
            @RequestParam List<Integer> idsUsuarios,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            HttpServletRequest request) {
        autorizar();
        validarUsuarios(idsUsuarios);
        validarFechas(desde, hasta);
        var actividades = repository.consultar(idsUsuarios, desde, hasta);
        byte[] contenido = formato.equals("excel") ? exportService.excel(actividades, desde, hasta)
                : exportService.pdf(actividades, desde, hasta);
        String extension = formato.equals("excel") ? "xlsx" : "pdf";
        String mime = formato.equals("excel")
                ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                : "application/pdf";
        logEventoService.registrarEvento(sesion.idUsuario(), "SEGURIDAD",
                formato.equals("excel") ? "EXPORTAR ACTIVIDADES POR GRUPO DE USUARIOS"
                        : "SOLICITAR IMPRESION ACTIVIDADES POR GRUPO DE USUARIOS",
                descripcion(idsUsuarios, desde, hasta, actividades.size())
                        + " | Formato=" + formato.toUpperCase(Locale.ROOT), request);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=Actividades_Grupo_Usuarios." + extension)
                .contentType(MediaType.parseMediaType(mime))
                .body(contenido);
    }

    private String descripcion(List<Integer> idsUsuarios, LocalDate desde, LocalDate hasta, int registros) {
        var seleccionados = repository.usuarios().stream()
                .filter(u -> idsUsuarios.contains(u.idUsuario())).toList();
        var nombres = seleccionados.stream()
                .map(u -> u.username() + (u.nombreCompleto().isBlank() ? "" : " - " + u.nombreCompleto()))
                .collect(Collectors.joining(", "));
        long cantidad = idsUsuarios.stream().distinct().count();
        long identificados = seleccionados.size();
        return "Desde=" + desde + " | Hasta=" + hasta
                + " | Usuarios seleccionados=" + cantidad
                + " | Usuarios=" + (nombres.isBlank() ? "NINGUNO IDENTIFICADO" : nombres)
                + (cantidad > identificados ? " | Usuarios no identificados=" + (cantidad - identificados) : "")
                + " | Registros=" + registros;
    }

    private void validarUsuarios(List<Integer> idsUsuarios) {
        if (idsUsuarios == null || idsUsuarios.size() < 2 || idsUsuarios.stream().distinct().count() < 2) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Seleccione al menos dos usuarios diferentes");
        }
    }

    private void validarFechas(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "La fecha inicial no puede ser posterior a la fecha final");
        }
    }
}
