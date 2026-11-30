package co.assip.erp.contabilidad.informes.pyg.individual;

import co.assip.erp.contabilidad.informes.balances.balance_detallado_mensual.BalanceDetalladoMensualRepository;
import co.assip.erp.contabilidad.informes.balances.balance_detallado_mensual.dto.BalanceDetalladoMensualRespuestaDTO.FirmasDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

/**
 * Expone el Estado de Excedentes o Pérdidas con formato individual.
 * Valida permisos y agencias en consultas y exportaciones.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/pyg/individual")
public class PyGIndividualController {

    private static final String EXCEL_MEDIA_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final PyGIndividualService service;
    private final PyGIndividualPdfService pdfService;
    private final PyGIndividualExcelService excelService;
    private final BalanceDetalladoMensualRepository balanceRepository;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService sesion;
    private final LogEventoService logEventoService;

    /**
     * Consulta un período contable con detalle opcional.
     * Restringe los resultados a las agencias autorizadas.
     */
    @GetMapping
    public ResponseEntity<PyGIndividualService.ResultadoPyG> consultar(
            @RequestParam Integer idAgencia,
            @RequestParam Integer ano,
            @RequestParam Integer mes,
            @RequestParam(defaultValue = "false") boolean incluirDetalle,
            HttpServletRequest request
    ) {
        validarAgencia(idAgencia);

        var agencia = consultarAgencia(idAgencia);
        var resultado = service.consultar(
                idAgencia,
                ano,
                mes,
                incluirDetalle
        );
        registrarAuditoria(agencia, resultado,
                "CONSULTAR EXCEDENTES O PERDIDAS CON FORMATO INDIVIDUAL", "", request);
        return ResponseEntity.ok(resultado);
    }

    /**
     * Genera el PDF del período solicitado.
     * Incorpora firmas institucionales únicamente si se solicitan.
     */
    @GetMapping(value = "/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportarPdf(
            @RequestParam Integer idAgencia,
            @RequestParam Integer ano,
            @RequestParam Integer mes,
            @RequestParam(defaultValue = "false") boolean incluirDetalle,
            @RequestParam(defaultValue = "true") boolean incluirFirmas,
            HttpServletRequest request
    ) {
        validarAgencia(idAgencia);

        var agencia = consultarAgencia(idAgencia);
        var resultado = service.consultar(
                idAgencia,
                ano,
                mes,
                incluirDetalle
        );

        FirmasDTO firmas = incluirFirmas
                ? balanceRepository.consultarFirmas(idAgencia)
                : null;

        byte[] documento = pdfService.generar(
                resultado,
                agencia.codigo(),
                agencia.nombre(),
                firmas
        );

        String archivo = nombreArchivo(
                "pdf",
                agencia.codigo(),
                resultado
        );

        registrarAuditoria(agencia, resultado,
                "EXPORTAR EXCEDENTES O PERDIDAS CON FORMATO INDIVIDUAL",
                " | Incluir firmas=" + (incluirFirmas ? "SI" : "NO")
                        + " | Formato=PDF | Archivo=" + archivo, request);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + archivo + "\""
                )
                .contentLength(documento.length)
                .body(documento);
    }

    /**
     * Genera el Excel del período con valores numéricos.
     * No consulta ni incorpora firmas institucionales.
     */
    @GetMapping(value = "/excel", produces = EXCEL_MEDIA_TYPE)
    public ResponseEntity<byte[]> exportarExcel(
            @RequestParam Integer idAgencia,
            @RequestParam Integer ano,
            @RequestParam Integer mes,
            @RequestParam(defaultValue = "false") boolean incluirDetalle,
            HttpServletRequest request
    ) {
        validarAgencia(idAgencia);

        var agencia = consultarAgencia(idAgencia);
        var resultado = service.consultar(
                idAgencia,
                ano,
                mes,
                incluirDetalle
        );

        byte[] documento = excelService.generar(
                resultado,
                agencia.codigo(),
                agencia.nombre()
        );

        String archivo = nombreArchivo(
                "xlsx",
                agencia.codigo(),
                resultado
        );

        registrarAuditoria(agencia, resultado,
                "EXPORTAR EXCEDENTES O PERDIDAS CON FORMATO INDIVIDUAL",
                " | Formato=EXCEL | Archivo=" + archivo, request);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(EXCEL_MEDIA_TYPE))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + archivo + "\""
                )
                .contentLength(documento.length)
                .body(documento);
    }

    /** Registra una sola operación funcional con los resultados ya calculados. */
    private void registrarAuditoria(
            BalanceDetalladoMensualRepository.Agencia agencia,
            PyGIndividualService.ResultadoPyG resultado,
            String accion,
            String detalle,
            HttpServletRequest request
    ) {
        String descripcion = "Agencia=" + agencia.codigo() + " - " + agencia.nombre()
                + " | Periodo=" + String.format("%04d-%02d", resultado.ano(), resultado.mes())
                + " | Incluir detalle=" + (resultado.incluirDetalle() ? "SI" : "NO")
                + " | Renglones=" + resultado.filas().size();

        var total = resultado.filas().stream()
                .filter(fila -> "TT".equals(fila.codigo()))
                .findFirst();

        if (total.isPresent()) {
            descripcion += " | Excedente o perdida=" + total.get().valor().toPlainString();
        }

        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD",
                accion, descripcion + detalle, request);
    }

    /**
     * Valida permisos funcionales y acceso a la agencia o al consolidado.
     * Impide consultar o exportar información no autorizada.
     */
    private void validarAgencia(Integer idAgencia) {
        if (idAgencia == null || idAgencia <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una agencia válida."
            );
        }

        var usuario = usuarioRepository.findById(sesion.idUsuario())
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new AccessDeniedException("El usuario autenticado no está activo."));

        accessValidator.validarAcceso(usuario, "CONTABILIDAD_VIEW");
        accessValidator.validarAcceso(usuario, "CONTABILIDAD_EXCEDENTES_PERDIDAS_VIEW");

        if ("00".equals(consultarAgencia(idAgencia).codigo())) {
            accessValidator.validarAcceso(usuario,
                    "CONTABILIDAD_EXCEDENTES_PERDIDAS_CONSOLIDADO_VIEW");
            return;
        }

        sesion.validarAgencia(idAgencia);
    }

    /**
     * Obtiene el código y nombre de la agencia seleccionada.
     * Reutiliza el catálogo del Balance detallado mensual.
     */
    private BalanceDetalladoMensualRepository.Agencia consultarAgencia(
            Integer idAgencia
    ) {
        return balanceRepository.listarAgencias()
                .stream()
                .filter(agencia ->
                        Objects.equals(agencia.idAgencia(), idAgencia)
                )
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "La agencia seleccionada no existe."
                ));
    }

    /**
     * Construye el nombre de descarga con agencia, período y detalle.
     * Diferencia las exportaciones resumidas de las detalladas.
     */
    private String nombreArchivo(
            String extension,
            String codigoAgencia,
            PyGIndividualService.ResultadoPyG resultado
    ) {
        return "pyg_individual_"
                + codigoAgencia + "_"
                + resultado.ano() + "_"
                + String.format("%02d", resultado.mes())
                + (resultado.incluirDetalle() ? "_detallado" : "")
                + "." + extension;
    }
}
