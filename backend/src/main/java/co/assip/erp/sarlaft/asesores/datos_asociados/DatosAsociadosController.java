package co.assip.erp.sarlaft.asesores.datos_asociados;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.sarlaft.asesores.datos_asociados.dto.DatosAsociadosResumenDTO;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/sarlaft/asesores/datos-asociados")
@RequiredArgsConstructor
public class DatosAsociadosController {
    private final DatosAsociadosService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService sesion;
    private final LogEventoService logEventoService;

    @GetMapping("/agencias")
    public ResponseEntity<?> agencias() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
        return ResponseEntity.ok(service.agenciasAutorizadas(SecurityUtils.getAgencias()));
    }

    @GetMapping("/consultar")
    public ResponseEntity<DatosAsociadosResumenDTO> consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Integer idAgencia) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
        List<Integer> permitidas = SecurityUtils.getAgencias();
        if (permitidas == null || permitidas.isEmpty()) {
            throw new SecurityException("No tiene agencias autorizadas.");
        }
        if (idAgencia != null) SecurityUtils.validarAgencia(idAgencia);
        if (fecha.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de corte no puede ser futura.");
        }
        List<Integer> agencias = idAgencia == null ? permitidas : List.of(idAgencia);
        var datos = service.resumenGenero(fecha, agencias);
        return ResponseEntity.ok(new DatosAsociadosResumenDTO(fecha, idAgencia, datos.total(), datos.hombres(), datos.mujeres(), datos.sinClasificar()));
    }

    @GetMapping(value = "/excel", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> excel(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Integer idAgencia,
            HttpServletRequest request) throws IOException {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
        List<Integer> permitidas = SecurityUtils.getAgencias();
        if (permitidas.isEmpty()) throw new SecurityException("No tiene agencias autorizadas.");
        if (idAgencia != null) SecurityUtils.validarAgencia(idAgencia);
        if (fecha.isAfter(LocalDate.now())) throw new IllegalArgumentException("La fecha de corte no puede ser futura.");
        List<Integer> agencias = idAgencia == null ? permitidas : List.of(idAgencia);
        String codigo = idAgencia == null ? "TODAS" : String.valueOf(idAgencia);
        String nombre = "SARLAFT_DATOS_ASOCIADOS_" + codigo + "_"
                + fecha.format(DateTimeFormatter.BASIC_ISO_DATE) + ".xlsx";
        byte[] archivo = service.generar(fecha, agencias);

        logEventoService.registrarEvento(
                sesion.idUsuario(),
                "SARLAFT",
                "EXPORTAR DATOS ASOCIADOS",
                "Informe=Datos asociados | Fecha corte=" + fecha
                        + " | Agencia=" + codigo
                        + " | Archivo=" + nombre,
                request
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .body(archivo);
    }
}
