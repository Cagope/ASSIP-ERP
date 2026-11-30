
package co.assip.erp.contabilidad.informes.balances.balance_detallado_mensual;

import co.assip.erp.contabilidad.informes.balances.balance_detallado_mensual.dto.BalanceDetalladoMensualFiltroDTO;
import co.assip.erp.contabilidad.informes.balances.balance_detallado_mensual.dto.BalanceDetalladoMensualRespuestaDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Expone la consulta y exportación del balance, respetando permisos y agencias autorizadas. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/balances/balance-detallado-mensual")
public class BalanceDetalladoMensualController {
    private final BalanceDetalladoMensualService service;
    private final BalanceDetalladoMensualPdfService pdfService;
    private final BalanceDetalladoMensualExcelService excelService;
    private final UsuarioSesionService sesion;
    private final LogEventoService logEventoService;

    /** Consulta el balance mensual o comparativo, validando permisos, agencia y períodos. */
    @PostMapping("/consultar")
    public ResponseEntity<BalanceDetalladoMensualRespuestaDTO> consultar(
            @RequestBody BalanceDetalladoMensualFiltroDTO filtro,
            HttpServletRequest request
    ) {
        BalanceDetalladoMensualRespuestaDTO balance = service.consultar(filtro);
        registrarAuditoria(balance, "CONSULTAR BALANCE DETALLADO MENSUAL", "", request);
        return ResponseEntity.ok(balance);
    }

    /**
     * Consulta los movimientos de una cuenta auxiliar en un período cerrado.
     * El servicio valida permisos, agencias, cuenta operable y paginación.
     */
    @PostMapping("/movimientos")
    public ResponseEntity<BalanceDetalladoMensualService.MovimientosCuentaRespuesta> consultarMovimientos(
            @RequestBody MovimientosCuentaSolicitud solicitud
    ) {
        return ResponseEntity.ok(service.consultarMovimientosCuenta(
                solicitud.idAgencia(),
                solicitud.ano(),
                solicitud.mes(),
                solicitud.codigoCuenta(),
                solicitud.pagina(),
                solicitud.tamanoPagina()
        ));
    }

    /** Recibe los filtros de movimientos sin crear un DTO adicional. */
    public record MovimientosCuentaSolicitud(
            Integer idAgencia,
            Integer ano,
            Integer mes,
            String codigoCuenta,
            Integer pagina,
            Integer tamanoPagina
    ) {}

    /** Genera el informe PDF a partir de los datos autorizados de la consulta. */
    @PostMapping(value = "/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportarPdf(
            @RequestBody BalanceDetalladoMensualFiltroDTO filtro,
            HttpServletRequest request
    ) {
        BalanceDetalladoMensualRespuestaDTO balance = service.consultar(filtro);
        byte[] documento = pdfService.generar(balance);

        String nombreArchivo = "balance_detallado_mensual_"
                + balance.codigoAgencia() + "_"
                + balance.ano() + "_"
                + String.format("%02d", balance.mes()) + ".pdf";

        registrarAuditoria(balance, "EXPORTAR BALANCE DETALLADO MENSUAL",
                " | Formato=PDF | Archivo=" + nombreArchivo, request);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + "\""
                )
                .contentLength(documento.length)
                .body(documento);
    }

    /** Genera el informe Excel con los mismos filtros y validaciones de la consulta. */
    @PostMapping(
            value = "/excel",
            produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    )
    public ResponseEntity<byte[]> exportarExcel(
            @RequestBody BalanceDetalladoMensualFiltroDTO filtro,
            HttpServletRequest request
    ) {
        BalanceDetalladoMensualRespuestaDTO balance = service.consultar(filtro);
        byte[] documento = excelService.generar(balance);

        String nombreArchivo = "balance_detallado_mensual_"
                + balance.codigoAgencia() + "_"
                + balance.ano() + "_"
                + String.format("%02d", balance.mes()) + ".xlsx";

        registrarAuditoria(balance, "EXPORTAR BALANCE DETALLADO MENSUAL",
                " | Formato=EXCEL | Archivo=" + nombreArchivo, request);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                ))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + "\""
                )
                .contentLength(documento.length)
                .body(documento);
    }
    /** Registra una acción funcional después de generar correctamente el informe. */
    private void registrarAuditoria(
            BalanceDetalladoMensualRespuestaDTO balance,
            String accion,
            String detalle,
            HttpServletRequest request
    ) {
        String descripcion = "Agencia=" + balance.codigoAgencia()
                + " - " + balance.nombreAgencia()
                + " | Periodo=" + String.format("%04d-%02d", balance.ano(), balance.mes())
                + " | Nivel=" + balance.nivel()
                + " | Solo balance=" + (balance.soloBalance() ? "SI" : "NO")
                + " | Comparar año anterior=" + (balance.compararAnoAnterior() ? "SI" : "NO")
                + " | Incluir firmas=" + (balance.incluirFirmas() ? "SI" : "NO")
                + " | Cuentas=" + balance.filas().size();
        if (balance.compararAnoAnterior()) {
            descripcion += " | Periodo comparativo="
                    + String.format("%04d-%02d", balance.anoComparativo(), balance.mesComparativo());
        }
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD",
                accion, descripcion + detalle, request);
    }
}
