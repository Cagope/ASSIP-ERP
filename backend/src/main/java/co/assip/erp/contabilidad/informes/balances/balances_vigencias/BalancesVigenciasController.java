package co.assip.erp.contabilidad.informes.balances.balances_vigencias;

import co.assip.erp.contabilidad.informes.balances.balances_vigencias.dto.BalancesVigenciasFiltroDTO;
import co.assip.erp.contabilidad.informes.balances.balances_vigencias.dto.BalancesVigenciasRespuestaDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Consulta y exportación del Balances por Vigencias sin ejecutar cierres. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/balances/balances-vigencias")
public class BalancesVigenciasController {
    private final BalancesVigenciasService service;
    private final BalancesVigenciasPdfService pdfService;
    private final BalancesVigenciasExcelService excelService;
    private final UsuarioSesionService sesion;
    private final LogEventoService logEventoService;

    @PostMapping("/consultar")
    public BalancesVigenciasRespuestaDTO consultar(@RequestBody BalancesVigenciasFiltroDTO filtro,
            HttpServletRequest request) {
        var resultado = service.consultar(filtro);
        registrarAuditoria(resultado, "CONSULTAR BALANCES POR VIGENCIAS", "", request);
        return resultado;
    }

    public record MovimientosSolicitud(Integer idAgencia, Integer ano,
            String codigoCuenta, Integer pagina, Integer tamanoPagina) {}

    @PostMapping("/movimientos")
    public BalancesVigenciasService.MovimientosCuentaRespuesta movimientos(
            @RequestBody MovimientosSolicitud solicitud) {
        return service.consultarMovimientosCuenta(solicitud.idAgencia(),
                solicitud.ano(), solicitud.codigoCuenta(),
                solicitud.pagina(), solicitud.tamanoPagina());
    }

    @GetMapping("/cuentas-principales")
    public List<BalancesVigenciasRepository.CuentaPrincipal> cuentas(
            @RequestParam Integer idAgencia) {
        return service.listarCuentas(idAgencia);
    }

    @PostMapping(value = "/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@RequestBody BalancesVigenciasFiltroDTO filtro,
            HttpServletRequest request) {
        var resultado = service.consultar(filtro);
        byte[] archivo = pdfService.generar(resultado);
        String nombreArchivo = "balances_vigencias_" + resultado.ano() + ".pdf";
        registrarAuditoria(resultado, "EXPORTAR BALANCES POR VIGENCIAS",
                " | Formato=PDF | Archivo=" + nombreArchivo, request);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=" + nombreArchivo)
                .contentLength(archivo.length).body(archivo);
    }

    @PostMapping(value = "/excel", produces =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> excel(@RequestBody BalancesVigenciasFiltroDTO filtro,
            HttpServletRequest request) {
        var resultado = service.consultar(filtro);
        byte[] archivo = excelService.generar(resultado);
        String nombreArchivo = "balances_vigencias_" + resultado.ano() + ".xlsx";
        registrarAuditoria(resultado, "EXPORTAR BALANCES POR VIGENCIAS",
                " | Formato=EXCEL | Archivo=" + nombreArchivo, request);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=" + nombreArchivo)
                .contentLength(archivo.length).body(archivo);
    }
    /** Registra una consulta o exportación funcional exitosa. */
    private void registrarAuditoria(BalancesVigenciasRespuestaDTO resultado,
            String accion, String detalle, HttpServletRequest request) {
        String descripcion = "Agencia=" + resultado.codigoAgencia()
                + " - " + resultado.nombreAgencia()
                + " | Vigencia=" + resultado.ano()
                + " | Nivel=" + resultado.nivel()
                + " | Incluir firmas=" + (resultado.incluirFirmas() ? "SI" : "NO")
                + " | Cuentas=" + resultado.filas().size();
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD",
                accion, descripcion + detalle, request);
    }
}
