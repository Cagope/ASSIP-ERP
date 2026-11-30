package co.assip.erp.contabilidad.comprobantes.importar;

import co.assip.erp.contabilidad.comprobantes.importar.dto.ComprobanteImportacionResponseDTO;
import co.assip.erp.contabilidad.comprobantes.consulta.ComprobantesConsultaRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.Locale;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

/**
 * Expone la validación y confirmación de comprobantes importados desde Excel.
 * La validación no contabiliza; la confirmación delega el registro definitivo.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/comprobantes/importar")
public class ComprobantesImportarController {

    private final ComprobantesImportarService comprobantesImportarService;
    private final ComprobantesConsultaRepository consultaRepository;
    private final UsuarioSesionService usuarioSesionService;
    private final LogEventoService logEventoService;

    /**
     * Valida el archivo y devuelve los movimientos y errores
     * para presentar la vista previa sin modificar la contabilidad.
     */
    @PostMapping(
            value = "/validar",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ComprobanteImportacionResponseDTO validar(
            @RequestParam("idAgencia") Integer idAgencia,
            @RequestPart("archivo") MultipartFile archivo
    ) {
        return comprobantesImportarService.validar(
                idAgencia,
                archivo
        );
    }

    /**
     * Revalida el Excel original y contabiliza un único comprobante.
     * Devuelve el número definitivo asignado por Contabilidad.
     */
    @Transactional
    @PostMapping(
            value = "/confirmar",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public String confirmar(
            @RequestParam("idAgencia") Integer idAgencia,
            @RequestParam("tipoComprobante") String tipoComprobante,
            @RequestParam("fechaContable") LocalDate fechaContable,
            @RequestParam("conceptoComprobante") String conceptoComprobante,
            @RequestPart("archivo") MultipartFile archivo,
            HttpServletRequest request
    ) {
        String numero = comprobantesImportarService.confirmar(
                idAgencia,
                tipoComprobante,
                fechaContable,
                conceptoComprobante,
                archivo,
                request
        );
        registrarAuditoria(idAgencia, tipoComprobante, numero, archivo, request);
        return numero;
    }

    /** Audita exclusivamente la importación confirmada. */
    private void registrarAuditoria(
            Integer idAgencia, String tipoComprobante, String numero,
            MultipartFile archivo, HttpServletRequest request
    ) {
        var cabecera = consultaRepository.consultarCabecera(
                idAgencia, tipoComprobante.trim().toUpperCase(Locale.ROOT), numero
        ).orElseThrow();
        var movimientos = consultaRepository.consultarMovimientos(
                cabecera.idAgencia(), cabecera.tipoComprobante(), cabecera.numeroComprobante());
        BigDecimal debitos = movimientos.stream()
                .map(ComprobantesConsultaRepository.MovimientoComprobante::valorDebito)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal creditos = movimientos.stream()
                .map(ComprobantesConsultaRepository.MovimientoComprobante::valorCredito)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        String tipo = cabecera.nombreTipoComprobante() == null
                ? cabecera.tipoComprobante()
                : cabecera.tipoComprobante() + " - " + cabecera.nombreTipoComprobante();
        String nombreArchivo = Objects.toString(archivo.getOriginalFilename(), "")
                .replaceAll("[\\r\\n|]", " ");
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),
                "CONTABILIDAD", "IMPORTAR COMPROBANTE",
                "Agencia=" + cabecera.codigoAgencia() + " - " + cabecera.nombreAgencia()
                        + " | Tipo=" + tipo
                        + " | Numero=" + cabecera.numeroComprobante()
                        + " | Fecha contable=" + cabecera.fechaContable()
                        + " | Concepto=" + cabecera.conceptoComprobante()
                        + " | Archivo=" + nombreArchivo
                        + " | Debitos=" + debitos.toPlainString()
                        + " | Creditos=" + creditos.toPlainString()
                        + " | Movimientos=" + movimientos.size()
                        + " | Origen=MANUAL", request);
    }
}
