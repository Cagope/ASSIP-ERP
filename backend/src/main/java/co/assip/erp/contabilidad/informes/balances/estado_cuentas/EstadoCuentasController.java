package co.assip.erp.contabilidad.informes.balances.estado_cuentas;

import co.assip.erp.contabilidad.informes.balances.estado_cuentas.dto.EstadoCuentasFiltroDTO;
import co.assip.erp.contabilidad.informes.balances.estado_cuentas.dto.EstadoCuentasRespuestaDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Consulta y exportación del Estado de Cuentas sin ejecutar cierres. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/balances/estado-cuentas")
public class EstadoCuentasController {
    private final EstadoCuentasService service;
    private final EstadoCuentasPdfService pdfService;
    private final EstadoCuentasExcelService excelService;
    private final UsuarioSesionService sesion;
    private final LogEventoService logEventoService;

    @PostMapping("/consultar")
    public EstadoCuentasRespuestaDTO consultar(@RequestBody EstadoCuentasFiltroDTO filtro,
            HttpServletRequest request) {
        var resultado = service.consultar(filtro);
        registrarAuditoria(resultado, "CONSULTAR ESTADO DE CUENTAS", "", request);
        return resultado;
    }

    public record MovimientosSolicitud(Integer idAgencia, LocalDate fechaCorte,
            String codigoCuenta, Integer pagina, Integer tamanoPagina) {}

    @PostMapping("/movimientos")
    public EstadoCuentasService.MovimientosCuentaRespuesta movimientos(
            @RequestBody MovimientosSolicitud solicitud) {
        return service.consultarMovimientosCuenta(solicitud.idAgencia(),
                solicitud.fechaCorte(), solicitud.codigoCuenta(),
                solicitud.pagina(), solicitud.tamanoPagina());
    }

    @GetMapping("/cuentas-principales")
    public List<EstadoCuentasRepository.CuentaPrincipal> cuentas(
            @RequestParam Integer idAgencia) {
        return service.listarCuentas(idAgencia);
    }

    @PostMapping(value = "/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@RequestBody EstadoCuentasFiltroDTO filtro,
            HttpServletRequest request) {
        var resultado = service.consultar(filtro);
        byte[] archivo = pdfService.generar(resultado);
        String nombreArchivo = "estado_cuentas_" + resultado.fechaCorte() + ".pdf";
        registrarAuditoria(resultado, "EXPORTAR ESTADO DE CUENTAS",
                " | Formato=PDF | Archivo=" + nombreArchivo, request);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=" + nombreArchivo)
                .contentLength(archivo.length).body(archivo);
    }

    @PostMapping(value = "/excel", produces =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> excel(@RequestBody EstadoCuentasFiltroDTO filtro,
            HttpServletRequest request) {
        var resultado = service.consultar(filtro);
        byte[] archivo = excelService.generar(resultado);
        String nombreArchivo = "estado_cuentas_" + resultado.fechaCorte() + ".xlsx";
        registrarAuditoria(resultado, "EXPORTAR ESTADO DE CUENTAS",
                " | Formato=EXCEL | Archivo=" + nombreArchivo, request);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=" + nombreArchivo)
                .contentLength(archivo.length).body(archivo);
    }
    /** Registra únicamente consultas y exportaciones funcionales exitosas. */
    private void registrarAuditoria(EstadoCuentasRespuestaDTO resultado,
            String accion, String detalle, HttpServletRequest request) {
        String cuenta = resultado.codigoCuentaPrincipal();
        String descripcion = "Agencia=" + resultado.codigoAgencia()
                + " - " + resultado.nombreAgencia()
                + " | Fecha corte=" + resultado.fechaCorte()
                + " | Cuenta principal=" + (cuenta == null || cuenta.isBlank() ? "TODAS" : cuenta)
                + " | Nivel=" + resultado.nivel()
                + " | Incluir firmas=" + (resultado.incluirFirmas() ? "SI" : "NO")
                + " | Cuentas=" + resultado.filas().size();
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD",
                accion, descripcion + detalle, request);
    }
}
