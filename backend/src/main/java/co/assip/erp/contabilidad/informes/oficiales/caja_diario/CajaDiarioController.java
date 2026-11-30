
package co.assip.erp.contabilidad.informes.oficiales.caja_diario;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

/**
 * Consulta y exporta el libro Caja - Diario por agencia autorizada.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/oficiales/caja-diario")
public class CajaDiarioController {

    private final CajaDiarioService service;
    private final CajaDiarioPdfService pdf;
    private final CajaDiarioExcelService excel;
    private final UsuarioSesionService sesion;
    private final LogEventoService logEventoService;

    /**
     * Devuelve libro diario, subtotales por fecha y resumen por cuenta.
     */
    @PostMapping("/consultar")
    public CajaDiarioService.Resultado consultar(
            @RequestBody CajaDiarioService.Filtro filtro, HttpServletRequest request) {

        var resultado = service.consultar(filtro);
        registrarAuditoria(resultado, "CONSULTAR CAJA Y DIARIO", "", request);
        return resultado;
    }

    /**
     * Genera las dos secciones en tamaño carta,
     * con presentación interna u oficial.
     */
    @PostMapping(
            value = "/pdf",
            produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> pdf(
            @RequestBody SolicitudPdf solicitud, HttpServletRequest request) {

        var resultado = service.consultar(solicitud.filtro());

        byte[] bytes = pdf.generar(
                resultado,
                solicitud.formato()
        );

        String nombreArchivo =
                "caja_diario_" + resultado.codigoAgencia() + "_" +
                        resultado.ano() + "_" +
                        (resultado.acumuladoAnual() ? "anual" : String.format("%02d", resultado.mes())) + ".pdf";

        registrarAuditoria(resultado, "EXPORTAR CAJA Y DIARIO",
                " | Formato=PDF | Presentacion=" + solicitud.formato() + " | Archivo=" + nombreArchivo, request);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + "\""
                )
                .body(bytes);
    }

    /**
     * Exporta las dos secciones con importes numéricos
     * compatibles con Excel.
     */
    @PostMapping(
            value = "/excel",
            produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    )
    public ResponseEntity<byte[]> excel(
            @RequestBody CajaDiarioService.Filtro filtro, HttpServletRequest request) {

        var resultado = service.consultar(filtro);

        String nombreArchivo =
                "caja_diario_" + resultado.codigoAgencia() + "_" +
                        resultado.ano() + "_" +
                        (resultado.acumuladoAnual() ? "anual" : String.format("%02d", resultado.mes())) + ".xlsx";

        byte[] bytes = excel.generar(resultado);
        registrarAuditoria(resultado, "EXPORTAR CAJA Y DIARIO",
                " | Formato=EXCEL | Archivo=" + nombreArchivo, request);
        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        )
                )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + "\""
                )
                .body(bytes);
    }

    private void registrarAuditoria(CajaDiarioService.Resultado r, String accion,
                                    String detalle, HttpServletRequest request) {
        String descripcion = "Agencia=" + r.codigoAgencia() + " - " + r.nombreAgencia()
                + " | Periodo=" + (r.acumuladoAnual() ? String.valueOf(r.ano()) : String.format("%04d-%02d", r.ano(), r.mes()))
                + " | Desde=" + r.desde() + " | Hasta=" + r.hasta()
                + " | Nivel=" + r.nivel() + " | Registros=" + r.diario().size()
                + " | Cuentas=" + r.resumen().size()
                + " | Debitos=" + r.totalDebito().toPlainString()
                + " | Creditos=" + r.totalCredito().toPlainString()
                + " | Diferencia=" + r.diferencia().toPlainString();
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD", accion, descripcion + detalle, request);
    }

    /**
     * Parámetros de exportación PDF.
     */
    public record SolicitudPdf(
            CajaDiarioService.Filtro filtro,
            String formato
    ) {
    }
}
