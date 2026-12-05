package co.assip.erp.cdat.informes.movimientos_diarios;

import co.assip.erp.cdat.informes.movimientos_diarios.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.util.*;
import java.math.BigDecimal;

@RestController
@RequestMapping("/cdat/informes/movimientos-diarios")
@RequiredArgsConstructor
public class CdatMovimientosDiariosController {
    private final CdatMovimientosDiariosService service;
    private final CdatMovimientosDiariosPdfService pdf;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "CDAT_INFORMES_VIEW");
    }

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        validar();
        return service.agencias();
    }

    @PostMapping("/consultar")
    public CdatMovimientosDiariosResponseDTO consultar(
            @RequestBody CdatMovimientosDiariosRequestDTO solicitud,
            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(solicitud);
        registrar(resultado, "CONSULTAR MOVIMIENTOS DIARIOS CDAT", http);
        return resultado;
    }

    @PostMapping("/pdf")
    public ResponseEntity<byte[]> pdf(
            @RequestBody CdatMovimientosDiariosRequestDTO solicitud,
            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(solicitud);
        byte[] bytes = pdf.generar(resultado);
        registrar(resultado, "GENERAR PDF MOVIMIENTOS DIARIOS CDAT", http);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "attachment; filename=movimientos_diarios_cdat.pdf")
                .body(bytes);
    }

    // Valida nuevamente los filtros y registra la exportación solicitada.
    @PostMapping("/auditar-excel")
    public ResponseEntity<Void> auditarExcel(
            @RequestBody CdatMovimientosDiariosRequestDTO solicitud,
            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(solicitud);
        registrar(resultado, "EXPORTAR EXCEL MOVIMIENTOS DIARIOS CDAT", http);
        return ResponseEntity.noContent().build();
    }

    private void registrar(CdatMovimientosDiariosResponseDTO resultado,
                           String accion, HttpServletRequest http) {
        var solicitud = resultado.solicitud();
        String agencia = solicitud.idAgencia() == null ? "TODAS AUTORIZADAS"
                : service.agencias().stream()
                    .filter(a -> solicitud.idAgencia().equals(((Number) a.get("id_agencia")).intValue()))
                    .map(a -> a.get("codigo_agencia").toString())
                    .findFirst().orElse("AUTORIZADA");
        String descripcion = "Movimientos=" + resultado.actual().size()
                + " | Agencia=" + agencia
                + " | Desde=" + solicitud.desde()
                + " | Hasta=" + solicitud.hasta()
                + " | Comparativo=" + solicitud.comparar()
                + " | CDAT=" + resultado.actual().stream()
                    .map(x -> x.get("id_cuenta_cdat")).distinct().count()
                + " | Débitos=" + total(resultado, "debitos")
                + " | Créditos=" + total(resultado, "creditos")
                + " | Movimiento neto=" + total(resultado, "neto");
        logEventoService.registrarEvento(sesion.idUsuario(), "CDAT", accion, descripcion, http);
    }

    private BigDecimal total(CdatMovimientosDiariosResponseDTO resultado, String campo) {
        return resultado.actual().stream()
                .map(x -> new BigDecimal(x.get(campo).toString()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
