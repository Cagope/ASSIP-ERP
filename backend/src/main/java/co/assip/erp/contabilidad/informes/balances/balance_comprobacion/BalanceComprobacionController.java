
package co.assip.erp.contabilidad.informes.balances.balance_comprobacion;

import co.assip.erp.contabilidad.informes.balances.balance_comprobacion.dto.BalanceComprobacionFiltroDTO;
import co.assip.erp.contabilidad.informes.balances.balance_comprobacion.dto.BalanceComprobacionRespuestaDTO;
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
@RequestMapping("/contabilidad/informes/balances/balance-comprobacion")
public class BalanceComprobacionController {
    private final BalanceComprobacionService service;
    private final BalanceComprobacionPdfService pdfService;
    private final BalanceComprobacionExcelService excelService;
    private final UsuarioSesionService sesion;
    private final LogEventoService logEventoService;

    /** Consulta el balance tradicional o comparativo, validando permisos, agencia y períodos. */
    @PostMapping("/consultar")
    public ResponseEntity<BalanceComprobacionRespuestaDTO> consultar(
            @RequestBody BalanceComprobacionFiltroDTO filtro,
            HttpServletRequest request
    ) {
        BalanceComprobacionRespuestaDTO balance = service.consultar(filtro);
        registrarAuditoria(balance, "CONSULTAR BALANCE DE COMPROBACION", "", request);
        return ResponseEntity.ok(balance);
    }

    /** Consulta movimientos paginados de una cuenta operable con validación de permisos y agencia. */
    @PostMapping("/movimientos")
    public ResponseEntity<BalanceComprobacionService.MovimientosCuentaRespuesta> consultarMovimientos(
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

    /** Agrupa los filtros de consulta sin introducir otro archivo DTO. */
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
            @RequestBody BalanceComprobacionFiltroDTO filtro,
            HttpServletRequest request
    ) {
        BalanceComprobacionRespuestaDTO balance = service.consultar(filtro);
        byte[] documento = pdfService.generar(balance);

        String nombreArchivo = "balance_comprobacion_"
                + balance.codigoAgencia() + "_"
                + balance.ano() + "_"
                + String.format("%02d", balance.mes()) + ".pdf";

        registrarAuditoria(balance, "EXPORTAR BALANCE DE COMPROBACION",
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
            @RequestBody BalanceComprobacionFiltroDTO filtro,
            HttpServletRequest request
    ) {
        BalanceComprobacionRespuestaDTO balance = service.consultar(filtro);
        byte[] documento = excelService.generar(balance);

        String nombreArchivo = "balance_comprobacion_"
                + balance.codigoAgencia() + "_"
                + balance.ano() + "_"
                + String.format("%02d", balance.mes()) + ".xlsx";

        registrarAuditoria(balance, "EXPORTAR BALANCE DE COMPROBACION",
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
            BalanceComprobacionRespuestaDTO balance,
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
