package co.assip.erp.seguridad.informes.actividades_generales;

import co.assip.erp.seguridad.informes.actividades_generales.dto.ActividadGeneralDTO;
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

@RestController
@RequestMapping("/seguridad/informes/actividades-generales")
@RequiredArgsConstructor
public class ActividadGeneralController {
    private final ActividadGeneralRepository repository;
    private final ActividadGeneralExportService exportService;
    private final UsuarioSesionService sesion;
    private final AccessValidator validator;
    private final LogEventoService logEventoService;

    private void autorizar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        validator.validarAcceso(usuario, "USUARIOS_VIEW");
    }

    @GetMapping
    public List<ActividadGeneralDTO> consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "") String usuario,
            @RequestParam(defaultValue = "") String modulo,
            @RequestParam(defaultValue = "") String actividad,
            HttpServletRequest request) {
        autorizar();
        validarFechas(desde, hasta);
        var datos = repository.consultar(desde, hasta, usuario, modulo, actividad);
        logEventoService.registrarEvento(sesion.idUsuario(), "SEGURIDAD",
                "CONSULTAR ACTIVIDADES GENERALES",
                descripcion(desde, hasta, usuario, modulo, actividad, datos.size()), request);
        return datos;
    }

    @GetMapping("/{formato:excel|pdf}")
    public ResponseEntity<byte[]> exportar(
            @PathVariable String formato,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "") String usuario,
            @RequestParam(defaultValue = "") String modulo,
            @RequestParam(defaultValue = "") String actividad,
            HttpServletRequest request) {
        autorizar();
        validarFechas(desde, hasta);
        var actividades = repository.consultar(desde, hasta, usuario, modulo, actividad);
        byte[] contenido = formato.equals("excel") ? exportService.excel(actividades, desde, hasta)
                : exportService.pdf(actividades, desde, hasta);
        String extension = formato.equals("excel") ? "xlsx" : "pdf";
        String mime = formato.equals("excel")
                ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                : "application/pdf";
        logEventoService.registrarEvento(sesion.idUsuario(), "SEGURIDAD",
                formato.equals("excel") ? "EXPORTAR ACTIVIDADES GENERALES"
                        : "SOLICITAR IMPRESION ACTIVIDADES GENERALES",
                descripcion(desde, hasta, usuario, modulo, actividad, actividades.size())
                        + " | Formato=" + formato.toUpperCase(java.util.Locale.ROOT), request);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=Actividades_Generales." + extension)
                .contentType(MediaType.parseMediaType(mime))
                .body(contenido);
    }

    private String descripcion(LocalDate desde, LocalDate hasta, String usuario,
                               String modulo, String actividad, int registros) {
        return "Desde=" + desde + " | Hasta=" + hasta
                + " | Usuario=" + filtro(usuario)
                + " | Modulo=" + filtro(modulo)
                + " | Actividad=" + filtro(actividad)
                + " | Registros=" + registros;
    }

    private String filtro(String valor) {
        return valor == null || valor.isBlank() ? "TODOS" : valor;
    }

    private void validarFechas(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "La fecha inicial no puede ser posterior a la fecha final");
        }
    }
}
