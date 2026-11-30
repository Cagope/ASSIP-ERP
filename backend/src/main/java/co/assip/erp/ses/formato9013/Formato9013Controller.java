
package co.assip.erp.ses.formato9013;

import co.assip.erp.ses.formato9013.dto.Formato9013DTO;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/ses/formatos/9013")
@RequiredArgsConstructor
public class Formato9013Controller {

    private final Formato9013Service formato9013Service;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;

    /**
     * Consulta el Formato 9013 - Aportes Sociales.
     *
     * La fecha de corte se recibe en formato yyyy-MM-dd.
     *
     * La información debe proceder de los cierres
     * mensuales definitivos de Depósitos, incluyendo
     * las agencias 2 y 3.
     *
     * Esta operación es exclusivamente de consulta.
     */
    @PreAuthorize("hasAuthority('SES_FORMATOS_VIEW')")
    @GetMapping
    public ResponseEntity<List<Formato9013DTO>> consultar(
            @RequestParam("fechaCorte")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCorte,
            HttpServletRequest request
    ) {

        List<Formato9013DTO> resultado =
                formato9013Service.consultar(
                        fechaCorte.toString()
                );

        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "SES",
                "CONSULTAR FORMATO 9013 APORTES SOCIALES",
                "Agencia=00 - CONSOLIDADO INSTITUCIONAL | Corte=" + fechaCorte
                        + " | Asociados=" + resultado.size(), request);
        return ResponseEntity.ok(resultado);
    }
    @PreAuthorize("hasAuthority('SES_FORMATOS_VIEW') and hasAuthority('SES_FORMATOS_GENERAR')")
    @PostMapping("/auditoria-exportacion")
    public ResponseEntity<Void> auditarExportacion(
            @RequestBody ExportacionAuditoria datos,
            HttpServletRequest request) {
        if (datos.fechaCorte() == null || datos.registros() <= 0
                || !("TXT".equals(datos.formato()) || "EXCEL".equals(datos.formato()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos de exportación inválidos.");
        }
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "SES",
                "TXT".equals(datos.formato()) ? "GENERAR FORMATO 9013 APORTES SOCIALES"
                        : "EXPORTAR FORMATO 9013 APORTES SOCIALES",
                "Agencia=00 - CONSOLIDADO INSTITUCIONAL | Corte=" + datos.fechaCorte()
                        + " | Asociados=" + datos.registros() + " | Formato=" + datos.formato(), request);
        return ResponseEntity.noContent().build();
    }

    public record ExportacionAuditoria(LocalDate fechaCorte, int registros, String formato) {}
}
