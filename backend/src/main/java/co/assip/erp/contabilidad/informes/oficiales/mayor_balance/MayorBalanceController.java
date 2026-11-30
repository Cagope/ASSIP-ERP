
package co.assip.erp.contabilidad.informes.oficiales.mayor_balance;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

/**
 * Consulta y exporta el libro Mayor y Balance por agencia autorizada.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/oficiales/mayor-balance")
public class MayorBalanceController {

    private final MayorBalanceService service;
    private final MayorBalancePdfService pdf;
    private final MayorBalanceExcelService excel;
    private final UsuarioSesionService sesion;
    private final LogEventoService logEventoService;

    /**
     * Devuelve saldos iniciales, movimientos y saldos finales.
     */
    @PostMapping("/consultar")
    public MayorBalanceService.Resultado consultar(
            @RequestBody MayorBalanceService.Filtro filtro, HttpServletRequest request) {

        var resultado = service.consultar(filtro);
        registrarAuditoria(resultado, "CONSULTAR MAYOR Y BALANCE", "", request);
        return resultado;
    }

    /**
     * Genera el libro Mayor y Balance,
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
                "mayor_balance_" + resultado.codigoAgencia() + "_" +
                        resultado.ano() + "_" +
                        (resultado.acumuladoAnual() ? "anual" : String.format("%02d", resultado.mes())) + ".pdf";

        registrarAuditoria(resultado, "EXPORTAR MAYOR Y BALANCE",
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
     * Exporta el libro con importes numéricos
     * compatibles con Excel.
     */
    @PostMapping(
            value = "/excel",
            produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    )
    public ResponseEntity<byte[]> excel(
            @RequestBody MayorBalanceService.Filtro filtro, HttpServletRequest request) {

        var resultado = service.consultar(filtro);

        String nombreArchivo =
                "mayor_balance_" + resultado.codigoAgencia() + "_" +
                        resultado.ano() + "_" +
                        (resultado.acumuladoAnual() ? "anual" : String.format("%02d", resultado.mes())) + ".xlsx";

        byte[] bytes = excel.generar(resultado);
        registrarAuditoria(resultado, "EXPORTAR MAYOR Y BALANCE",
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

    private void registrarAuditoria(MayorBalanceService.Resultado r, String accion,
                                    String detalle, HttpServletRequest request) {
        String descripcion = "Agencia=" + r.codigoAgencia() + " - " + r.nombreAgencia()
                + " | Periodo=" + (r.acumuladoAnual() ? String.valueOf(r.ano()) : String.format("%04d-%02d", r.ano(), r.mes()))
                + " | Desde=" + r.desde() + " | Hasta=" + r.hasta()
                + " | Nivel=" + r.nivel() + " | Registros=" + r.filas().size()
                + " | DebitoAnterior=" + r.totales().debitoAnterior().toPlainString()
                + " | CreditoAnterior=" + r.totales().creditoAnterior().toPlainString()
                + " | DebitoMovimiento=" + r.totales().debitoMovimiento().toPlainString()
                + " | CreditoMovimiento=" + r.totales().creditoMovimiento().toPlainString()
                + " | DebitoSaldo=" + r.totales().debitoSaldo().toPlainString()
                + " | CreditoSaldo=" + r.totales().creditoSaldo().toPlainString()
                + " | DiferenciaMovimiento=" + r.diferenciaMovimiento().toPlainString()
                + " | DiferenciaSaldo=" + r.diferenciaSaldo().toPlainString();
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD", accion, descripcion + detalle, request);
    }

    /**
     * Parámetros de exportación PDF.
     */
    public record SolicitudPdf(
            MayorBalanceService.Filtro filtro,
            String formato
    ) {
    }
}
