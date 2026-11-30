package co.assip.erp.cajas.informes.movimientos_recaudos_convenios;

import co.assip.erp.cajas.informes.movimientos_recaudos_convenios.dto.*;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.util.Map;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cajas/informes/movimientos-recaudos-convenios")
@RequiredArgsConstructor
public class MovimientosRecaudosConveniosController {
    private final MovimientosRecaudosConveniosService service;
    private final MovimientosRecaudosConveniosExcelService excelService;
    private final LogEventoService logEventoService;

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() { return service.agencias(); }

    @GetMapping("/convenios")
    public List<Map<String, Object>> convenios(@RequestParam Integer idAgencia) {
        return service.convenios(idAgencia);
    }

    @PostMapping("/consultar")
    public MovimientosRecaudosConveniosResultadoDTO consultar(
            @RequestBody MovimientosRecaudosConveniosRequestDTO request,
            HttpServletRequest httpRequest) {
        var resultado = service.consultar(request);
        auditar("CONSULTAR MOVIMIENTOS RECAUDOS CONVENIOS", request, resultado, httpRequest);
        return resultado;
    }
    @PostMapping(value = "/excel", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> excel(
            @RequestBody MovimientosRecaudosConveniosRequestDTO request,
            HttpServletRequest httpRequest) {
        // La consulta vuelve a validar las agencias autorizadas por JWT.
        var resultado = service.consultar(request);
        byte[] archivo = excelService.generar(request, resultado);
        auditar("EXPORTAR EXCEL MOVIMIENTOS RECAUDOS CONVENIOS", request, resultado, httpRequest);
        String nombre = "movimientos_recaudos_convenios_" + request.getFechaDesde()
            + "_" + request.getFechaHasta() + ".xlsx";
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
            .contentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(archivo);
    }

    /** Una actuación funcional por consulta o exportación exitosa. */
    private void auditar(
            String accion,
            MovimientosRecaudosConveniosRequestDTO filtro,
            MovimientosRecaudosConveniosResultadoDTO resultado,
            HttpServletRequest httpRequest) {
        String agencia = service.agencias().stream()
            .filter(a -> filtro.getIdAgencia().equals(((Number) a.get("idAgencia")).intValue()))
            .map(a -> String.valueOf(a.get("codigoAgencia")) + " - " + a.get("nombreAgencia"))
            .findFirst().orElse(String.valueOf(filtro.getIdAgencia()));
        String convenio = "TODOS";
        if (filtro.getIdConvenio() != null) {
            convenio = service.convenios(filtro.getIdAgencia()).stream()
                .filter(c -> filtro.getIdConvenio().equals(((Number) c.get("idConvenio")).longValue()))
                .map(c -> String.valueOf(c.get("codigoConvenio")) + " - " + c.get("nombreConvenio"))
                .findFirst().orElse(String.valueOf(filtro.getIdConvenio()));
        }
        String descripcion = "Agencia: " + agencia
            + " | Desde: " + filtro.getFechaDesde()
            + " | Hasta: " + filtro.getFechaHasta()
            + " | Convenio: " + convenio
            + " | Registros: " + resultado.getCantidadRecaudos()
            + " | Procesados: " + resultado.getCantidadProcesados()
            + " | Total procesado: " + resultado.getValorProcesado()
            + " | Recibidos: " + resultado.getCantidadRecibidos()
            + " | Total recibido: " + resultado.getValorRecibido();
        logEventoService.registrarEvento(SecurityUtils.getIdUsuario(),
            "CAJAS", accion, descripcion, httpRequest);
    }

}
