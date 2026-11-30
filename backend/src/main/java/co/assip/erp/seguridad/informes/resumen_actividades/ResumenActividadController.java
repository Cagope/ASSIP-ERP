package co.assip.erp.seguridad.informes.resumen_actividades;

import co.assip.erp.seguridad.informes.resumen_actividades.dto.ResumenActividadDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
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

@RestController
@RequestMapping("/seguridad/informes/resumen-actividades")
@RequiredArgsConstructor
public class ResumenActividadController {
    private final ResumenActividadRepository repository;
    private final ResumenActividadExportService exportService;
    private final UsuarioSesionService sesion;
    private final AccessValidator validator;

    private void autorizar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        validator.validarAcceso(usuario, "USUARIOS_VIEW");
    }

    private void validar(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || desde.isAfter(hasta)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccione un rango de fechas válido");
        }
    }

    @GetMapping
    public List<ResumenActividadDTO> consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String usuario,
            @RequestParam(required = false) String modulo,
            @RequestParam(required = false) String actividad) {
        autorizar();
        validar(desde, hasta);
        return repository.consultar(desde, hasta, usuario, modulo, actividad);
    }

    @GetMapping("/{formato:excel|pdf}")
    public ResponseEntity<byte[]> exportar(
            @PathVariable String formato,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String usuario,
            @RequestParam(required = false) String modulo,
            @RequestParam(required = false) String actividad) {
        autorizar();
        validar(desde, hasta);
        var datos = repository.consultar(desde, hasta, usuario, modulo, actividad);
        byte[] contenido = formato.equals("excel")
                ? exportService.excel(datos, repository.consultarDetalle(desde, hasta, usuario, modulo, actividad), desde, hasta)
                : exportService.pdf(datos, desde, hasta);
        String extension = formato.equals("excel") ? "xlsx" : "pdf";
        String mime = formato.equals("excel")
                ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" : "application/pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Resumen_Actividades." + extension)
                .contentType(MediaType.parseMediaType(mime))
                .body(contenido);
    }
}
