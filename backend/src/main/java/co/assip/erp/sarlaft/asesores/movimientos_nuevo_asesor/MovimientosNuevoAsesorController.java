package co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor;

import co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/sarlaft/asesores/movimientos-nuevo-asesor")
@RequiredArgsConstructor
public class MovimientosNuevoAsesorController {
    private final MovimientosNuevoAsesorService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService sesion;
    private final LogEventoService logEventoService;

    private List<Integer> agencias(Integer idAgencia) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
        List<Integer> permitidas = SecurityUtils.getAgencias();
        if (permitidas == null || permitidas.isEmpty())
            throw new SecurityException("No tiene agencias autorizadas.");
        if (idAgencia != null) SecurityUtils.validarAgencia(idAgencia);
        return idAgencia == null ? permitidas : List.of(idAgencia);
    }

    @GetMapping("/agencias")
    public List<AgenciaMovimientosNuevoAsesorDTO> agencias() {
        return service.agenciasAutorizadas(agencias(null));
    }

    @GetMapping("/consultar")
    public MovimientosNuevoAsesorResumenDTO consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicial,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFinal,
            @RequestParam(required = false) Integer idAgencia,
            @RequestParam(defaultValue = "0") BigDecimal valorMinimo,
            @RequestParam(defaultValue = "1") int pagina,
            @RequestParam(defaultValue = "25") int tamano,
            @RequestParam(defaultValue = "false") boolean auditar,
            HttpServletRequest request) {
        MovimientosNuevoAsesorResumenDTO resultado = service.resumen(
                fechaInicial, fechaFinal, agencias(idAgencia), valorMinimo, pagina, tamano);
        if (auditar) {
            logEventoService.registrarEvento(
                    sesion.idUsuario(),
                    "SARLAFT",
                    "CONSULTAR MOVIMIENTOS NUEVO ASESOR",
                    "Informe=Movimientos Nuevo Asesor | Fecha inicio=" + fechaInicial
                            + " | Fecha fin=" + fechaFinal
                            + " | Agencia=" + (idAgencia == null ? "TODAS AUTORIZADAS" : idAgencia)
                            + " | Valor mínimo=" + valorMinimo
                            + " | Movimientos=" + resultado.totalMovimientosNuevoAsesor()
                            + " | Asociados=" + resultado.totalAsociados(),
                    request
            );
        }
        return resultado;
    }

    @GetMapping(value = "/excel", produces =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> excel(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicial,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFinal,
            @RequestParam(required = false) Integer idAgencia,
            @RequestParam(defaultValue = "0") BigDecimal valorMinimo,
            HttpServletRequest request) throws IOException {
        byte[] contenido = service.excel(fechaInicial, fechaFinal, agencias(idAgencia), valorMinimo);
        String nombre = "SARLAFT_MOVTOS_NUEVO_ASESOR_" +
                fechaInicial.format(DateTimeFormatter.BASIC_ISO_DATE) + "_" +
                fechaFinal.format(DateTimeFormatter.BASIC_ISO_DATE) + ".xlsx";
        logEventoService.registrarEvento(
                sesion.idUsuario(),
                "SARLAFT",
                "EXPORTAR MOVIMIENTOS NUEVO ASESOR",
                "Informe=Movimientos Nuevo Asesor | Fecha inicio=" + fechaInicial
                        + " | Fecha fin=" + fechaFinal
                        + " | Agencia=" + (idAgencia == null ? "TODAS AUTORIZADAS" : idAgencia)
                        + " | Valor mínimo=" + valorMinimo
                        + " | Archivo=" + nombre,
                request
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .body(contenido);
    }
}
