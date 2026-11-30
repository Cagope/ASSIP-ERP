package co.assip.erp.seguridad.informes.actividades_modulo;

import co.assip.erp.seguridad.informes.actividades_modulo.dto.ActividadModuloDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/seguridad/informes/actividades-modulo")
@RequiredArgsConstructor
public class ActividadModuloController {
    private final ActividadModuloRepository repository;
    private final ActividadModuloExportService exportService;
    private final UsuarioSesionService sesion;
    private final AccessValidator validator;
    private final LogEventoService logEventoService;

    private void autorizar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        validator.validarAcceso(usuario, "USUARIOS_VIEW");
    }

    @GetMapping("/modulos")
    public List<String> modulos() {
        autorizar();
        return repository.modulos();
    }

    @GetMapping
    public List<ActividadModuloDTO> consultar(
            @RequestParam String modulo,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            HttpServletRequest request) {
        autorizar();
        String moduloValidado = validar(modulo, desde, hasta);
        var actividades = repository.consultar(moduloValidado, desde, hasta);
        logEventoService.registrarEvento(sesion.idUsuario(), "SEGURIDAD",
                "CONSULTAR ACTIVIDADES POR MODULO",
                descripcion(moduloValidado, desde, hasta, actividades.size()), request);
        return actividades;
    }

    @GetMapping("/{formato:excel|pdf}")
    public ResponseEntity<byte[]> exportar(
            @PathVariable String formato,
            @RequestParam String modulo,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            HttpServletRequest request) {
        autorizar();
        String moduloValidado = validar(modulo, desde, hasta);
        var actividades = repository.consultar(moduloValidado, desde, hasta);
        byte[] contenido = formato.equals("excel") ? exportService.excel(actividades, desde, hasta)
                : exportService.pdf(actividades, desde, hasta);
        String extension = formato.equals("excel") ? "xlsx" : "pdf";
        String mime = formato.equals("excel")
                ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" : "application/pdf";
        logEventoService.registrarEvento(sesion.idUsuario(), "SEGURIDAD",
                formato.equals("excel") ? "EXPORTAR ACTIVIDADES POR MODULO"
                        : "SOLICITAR IMPRESION ACTIVIDADES POR MODULO",
                descripcion(moduloValidado, desde, hasta, actividades.size())
                        + " | Formato=" + formato.toUpperCase(Locale.ROOT), request);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Actividades_Por_Modulo." + extension)
                .contentType(MediaType.parseMediaType(mime))
                .body(contenido);
    }

    private String descripcion(String modulo, LocalDate desde, LocalDate hasta, int registros) {
        return "Desde=" + desde + " | Hasta=" + hasta
                + " | Modulo=" + modulo + " | Registros=" + registros;
    }

    private String validar(String modulo, LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha inicial no puede ser posterior a la fecha final");
        }
        if (modulo == null || modulo.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccione un módulo");
        }
        String valor = modulo.trim().toUpperCase(Locale.ROOT);
        if (!repository.modulos().contains(valor)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Módulo no disponible");
        }
        return valor;
    }
}
