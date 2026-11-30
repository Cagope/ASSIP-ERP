package co.assip.erp.contabilidad.informes.pyg.comparado;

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
 * Expone el Estado de Excedentes o Pérdidas con formato comparado.
 * Controla permisos, agencias y exportaciones de los dos períodos.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/pyg/comparado")
public class PyGComparadoController {

    private static final String EXCEL_MEDIA_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final PyGComparadoService service;
    private final PyGComparadoPdfService pdfService;
    private final PyGComparadoExcelService excelService;
    private final BalanceDetalladoMensualRepository balanceRepository;
    private final UsuarioSesionService sesion;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    /**
     * Consulta los dos períodos seleccionados.
     * Restringe la información a las agencias autorizadas en la sesión.
     */
    @GetMapping
    public ResponseEntity<PyGComparadoService.ResultadoPyG> consultar(
            @RequestParam Integer idAgencia,
            @RequestParam Integer anoPeriodo1,
            @RequestParam Integer mesPeriodo1,
            @RequestParam Integer anoPeriodo2,
            @RequestParam Integer mesPeriodo2,
            HttpServletRequest request
    ) {
        validarAgencia(idAgencia);

        var agencia = consultarAgencia(idAgencia);
        var resultado = service.consultar(
                idAgencia,
                anoPeriodo1,
                mesPeriodo1,
                anoPeriodo2,
                mesPeriodo2
        );
        registrarAuditoria(agencia, resultado, "CONSULTAR EXCEDENTES O PERDIDAS CON FORMATO COMPARADO", "", request);
        return ResponseEntity.ok(resultado);
    }

    /**
     * Genera el informe PDF de los dos períodos.
     * Incorpora las firmas institucionales cuando se solicitan.
     */
    @GetMapping(value = "/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportarPdf(
            @RequestParam Integer idAgencia,
            @RequestParam Integer anoPeriodo1,
            @RequestParam Integer mesPeriodo1,
            @RequestParam Integer anoPeriodo2,
            @RequestParam Integer mesPeriodo2,
            @RequestParam(defaultValue = "true") boolean incluirFirmas,
            HttpServletRequest request
    ) {
        validarAgencia(idAgencia);

        var agencia = consultarAgencia(idAgencia);
        var resultado = service.consultar(
                idAgencia,
                anoPeriodo1,
                mesPeriodo1,
                anoPeriodo2,
                mesPeriodo2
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
                "pdf", agencia.codigo(), resultado
        );

        registrarAuditoria(agencia, resultado, "EXPORTAR EXCEDENTES O PERDIDAS CON FORMATO COMPARADO",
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
     * Genera el Excel comparativo con importes numéricos.
     * Conserva los mismos períodos, resultados y firmas opcionales.
     */
    @GetMapping(value = "/excel", produces = EXCEL_MEDIA_TYPE)
    public ResponseEntity<byte[]> exportarExcel(
            @RequestParam Integer idAgencia,
            @RequestParam Integer anoPeriodo1,
            @RequestParam Integer mesPeriodo1,
            @RequestParam Integer anoPeriodo2,
            @RequestParam Integer mesPeriodo2,
            @RequestParam(defaultValue = "true") boolean incluirFirmas,
            HttpServletRequest request
    ) {
        validarAgencia(idAgencia);

        var agencia = consultarAgencia(idAgencia);
        var resultado = service.consultar(
                idAgencia,
                anoPeriodo1,
                mesPeriodo1,
                anoPeriodo2,
                mesPeriodo2
        );

        FirmasDTO firmas = incluirFirmas
                ? balanceRepository.consultarFirmas(idAgencia)
                : null;

        byte[] documento = excelService.generar(
                resultado,
                agencia.codigo(),
                agencia.nombre(),
                firmas
        );

        String archivo = nombreArchivo(
                "xlsx", agencia.codigo(), resultado
        );

        registrarAuditoria(agencia, resultado, "EXPORTAR EXCEDENTES O PERDIDAS CON FORMATO COMPARADO",
                " | Incluir firmas=" + (incluirFirmas ? "SI" : "NO")
                        + " | Formato=EXCEL | Archivo=" + archivo, request);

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
            PyGComparadoService.ResultadoPyG resultado,
            String accion,
            String detalle,
            HttpServletRequest request
    ) {
        String descripcion = "Agencia=" + agencia.codigo() + " - " + agencia.nombre()
                + " | Periodo 1=" + String.format("%04d-%02d", resultado.anoPeriodo1(), resultado.mesPeriodo1())
                + " | Periodo 2=" + String.format("%04d-%02d", resultado.anoPeriodo2(), resultado.mesPeriodo2())
                + " | Renglones=" + resultado.filas().size();

        var total = resultado.filas().stream()
                .filter(fila -> "TT".equals(fila.codigo()))
                .findFirst();

        if (total.isPresent()) {
            var fila = total.get();
            descripcion += " | Excedente o perdida periodo 1=" + fila.periodo1().toPlainString()
                    + " | Excedente o perdida periodo 2=" + fila.periodo2().toPlainString()
                    + " | Variacion=" + fila.variacion().toPlainString();
        }

        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD",
                accion, descripcion + detalle, request);
    }

    /**
     * Valida permisos funcionales y agencias individuales.
     * El consolidado requiere autorización institucional específica.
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

    /** Obtiene el código y nombre institucional de la agencia. */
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

    /** Identifica la agencia y ambos períodos en el archivo exportado. */
    private String nombreArchivo(
            String extension,
            String codigoAgencia,
            PyGComparadoService.ResultadoPyG resultado
    ) {
        return "pyg_comparado_"
                + codigoAgencia + "_"
                + resultado.anoPeriodo1() + "-"
                + String.format("%02d", resultado.mesPeriodo1()) + "_"
                + resultado.anoPeriodo2() + "-"
                + String.format("%02d", resultado.mesPeriodo2())
                + "." + extension;
    }
}
