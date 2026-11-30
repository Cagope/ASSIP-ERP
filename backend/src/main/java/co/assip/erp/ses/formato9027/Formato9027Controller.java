package co.assip.erp.ses.formato9027;

import co.assip.erp.ses.formato9027.dto.Formato9027DTO;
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
@RequestMapping("/ses/formatos/9027")
@RequiredArgsConstructor
public class Formato9027Controller {
    private final Formato9027Service service;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;

    @GetMapping
    @PreAuthorize("hasAuthority('SES_FORMATOS_VIEW')")
    public ResponseEntity<List<Formato9027DTO>> consultar(
            @RequestParam("fechaCorte")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte,
            HttpServletRequest request) {
        List<Formato9027DTO> resultado = service.consultar(fechaCorte);
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "SES",
                "CONSULTAR FORMATO 9027 CARTERA INDIVIDUAL",
                "Agencia=00 - CONSOLIDADO INSTITUCIONAL | Corte=" + fechaCorte
                        + " | Creditos=" + resultado.size(), request);
        return ResponseEntity.ok(resultado);
    }

    @PreAuthorize("hasAuthority('SES_FORMATOS_VIEW') and hasAuthority('SES_FORMATOS_GENERAR')")
    @PostMapping("/auditoria-exportacion")
    public ResponseEntity<Void> auditarExportacion(
            @RequestBody ExportacionAuditoria datos,
            HttpServletRequest request) {
        if (datos.fechaCorte() == null || datos.registros() <= 0
                || !("CSV".equals(datos.formato()) || "EXCEL".equals(datos.formato()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos de exportación inválidos.");
        }
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "SES",
                "CSV".equals(datos.formato()) ? "GENERAR FORMATO 9027 CARTERA INDIVIDUAL"
                        : "EXPORTAR FORMATO 9027 CARTERA INDIVIDUAL",
                "Agencia=00 - CONSOLIDADO INSTITUCIONAL | Corte=" + datos.fechaCorte()
                        + " | Creditos=" + datos.registros() + " | Formato=" + datos.formato(), request);
        return ResponseEntity.noContent().build();
    }

    public record ExportacionAuditoria(LocalDate fechaCorte, int registros, String formato) {}
}
