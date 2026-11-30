
package co.assip.erp.ses.formato9999;

import co.assip.erp.ses.formato9999.dto.Formato9999DTO;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/ses/asociados")
@RequiredArgsConstructor
public class Formato9999Controller {

    private final Formato9999Service asociadosService;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;

    /**
     * Consulta los asociados para el reporte SES.
     *
     * La fecha de entrada utiliza yyyy-MM-dd.
     *
     * Los datos devueltos incluyen CODENTIDAD,
     * FECHACORTE y fechas en formato ddMMyyyy.
     *
     * No modifica información de la base de datos.
     */
    @PreAuthorize("hasAuthority('SES_FORMATOS_VIEW')")
    @GetMapping
    public ResponseEntity<List<Formato9999DTO>> consultar(
            @RequestParam("fechaCorte")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,
            @RequestParam(value = "auditar", defaultValue = "true") boolean auditar,
            HttpServletRequest request
    ) {

        List<Formato9999DTO> asociados =
                asociadosService.consultar(
                        fechaCorte.toString()
                );

        if (auditar) {
            logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "SES",
                    "CONSULTAR FORMATO 9999 ASOCIADOS",
                    "Agencia=00 - CONSOLIDADO INSTITUCIONAL | Corte=" + fechaCorte
                            + " | Asociados=" + asociados.size(), request);
        }
        return ResponseEntity.ok(asociados);
    }
    @PreAuthorize("hasAuthority('SES_FORMATOS_GENERAR')")
    @PostMapping("/auditoria-exportacion")
    public ResponseEntity<Void> auditarExportacion(
            @RequestBody ExportacionAuditoria datos,
            HttpServletRequest request) {
        if (datos.fechaCorte() == null || datos.registros() <= 0
                || !("TXT".equals(datos.formato()) || "EXCEL".equals(datos.formato()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos de exportación inválidos.");
        }
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "SES",
                "TXT".equals(datos.formato()) ? "GENERAR FORMATO 9999 ASOCIADOS"
                        : "EXPORTAR FORMATO 9999 ASOCIADOS",
                "Agencia=00 - CONSOLIDADO INSTITUCIONAL | Corte=" + datos.fechaCorte()
                        + " | Asociados=" + datos.registros() + " | Formato=" + datos.formato(), request);
        return ResponseEntity.noContent().build();
    }

    public record ExportacionAuditoria(LocalDate fechaCorte, int registros, String formato) {}
}
