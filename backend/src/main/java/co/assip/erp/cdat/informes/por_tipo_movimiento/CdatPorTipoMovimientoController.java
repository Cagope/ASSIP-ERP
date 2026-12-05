package co.assip.erp.cdat.informes.por_tipo_movimiento;

import co.assip.erp.cdat.informes.por_tipo_movimiento.dto.*;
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
@RequestMapping("/cdat/informes/por-tipo-movimiento")
@RequiredArgsConstructor
public class CdatPorTipoMovimientoController {
    private final CdatPorTipoMovimientoService service;
    private final CdatPorTipoMovimientoPdfService pdf;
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

    @GetMapping("/tipos")
    public List<Map<String, Object>> tipos() {
        validar();
        return service.tipos();
    }

    @PostMapping("/consultar")
    public CdatPorTipoMovimientoResponseDTO consultar(
            @RequestBody CdatPorTipoMovimientoRequestDTO solicitud,
            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(solicitud);
        registrar(resultado, "CONSULTAR POR TIPO DE MOVIMIENTO CDAT", http);
        return resultado;
    }

    @PostMapping("/pdf")
    public ResponseEntity<byte[]> pdf(
            @RequestBody CdatPorTipoMovimientoRequestDTO solicitud,
            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(solicitud);
        byte[] bytes = pdf.generar(resultado);
        registrar(resultado, "GENERAR PDF POR TIPO DE MOVIMIENTO CDAT", http);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "attachment; filename=por_tipo_movimiento_cdat.pdf")
                .body(bytes);
    }

    // Revalida los filtros de la exportación realizada en el frontend.
    @PostMapping("/auditoria-excel")
    public ResponseEntity<Void> auditarExcel(
            @RequestBody CdatPorTipoMovimientoRequestDTO solicitud,
            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(solicitud);
        registrar(resultado, "EXPORTAR EXCEL POR TIPO DE MOVIMIENTO CDAT", http);
        return ResponseEntity.noContent().build();
    }

    private void registrar(CdatPorTipoMovimientoResponseDTO resultado,
                           String accion, HttpServletRequest http) {
        var solicitud = resultado.solicitud();
        String agencia = solicitud.idAgencia() == null ? "TODAS AUTORIZADAS" :
                service.agencias().stream()
                        .filter(a -> solicitud.idAgencia().equals(((Number) a.get("id_agencia")).intValue()))
                        .map(a -> a.get("codigo_agencia").toString())
                        .findFirst().orElse("AUTORIZADA");
        String tipo = service.tipos().stream()
                .filter(t -> solicitud.tipoMovimiento().equals(t.get("codigo_movimiento")))
                .map(t -> Objects.toString(t.get("descripcion"), ""))
                .findFirst().orElse("");
        long certificados = resultado.actual().stream()
                .map(x -> x.get("id_cuenta_cdat")).distinct().count();
        String descripcion = "Tipo movimiento=" + solicitud.tipoMovimiento() + " - " + tipo
                + " | Movimientos=" + resultado.actual().size()
                + " | Agencia=" + agencia
                + " | Desde=" + solicitud.desde()
                + " | Hasta=" + solicitud.hasta()
                + " | Comparativo=" + solicitud.comparar()
                + " | CDAT=" + certificados
                + " | Débitos=" + sumar(resultado, "debitos")
                + " | Créditos=" + sumar(resultado, "creditos")
                + " | Movimiento neto=" + sumar(resultado, "neto");
        logEventoService.registrarEvento(sesion.idUsuario(), "CDAT", accion, descripcion, http);
    }

    private BigDecimal sumar(CdatPorTipoMovimientoResponseDTO resultado, String campo) {
        return resultado.actual().stream()
                .map(x -> new BigDecimal(x.get(campo).toString()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
