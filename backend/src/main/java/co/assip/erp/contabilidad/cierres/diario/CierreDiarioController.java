package co.assip.erp.contabilidad.cierres.diario;

import co.assip.erp.contabilidad.cierres.diario.dto.CierreDiarioInformeDTO;
import co.assip.erp.contabilidad.cierres.diario.dto.CierreDiarioMensualDTO;
import co.assip.erp.contabilidad.cierres.diario.dto.CierreDiarioRequestDTO;
import co.assip.erp.contabilidad.cierres.diario.dto.CierreDiarioResumenDTO;
import co.assip.erp.general.agencia.AgenciaRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import org.springframework.transaction.annotation.Transactional;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * Expone la consulta mensual, consulta diaria, cierre, reapertura
 * e informe contable por agencia y fecha.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/cierres/diario")
public class CierreDiarioController {

    private final CierreDiarioService service;
    private final AgenciaRepository agencias;
    private final UsuarioSesionService sesion;
    private final LogEventoService logEventoService;

    /** Consulta los días del mes, sus estados y resultados contables. */
    @GetMapping("/mes")
    public CierreDiarioMensualDTO consultarMes(
            @RequestParam Integer idAgencia,
            @RequestParam int ano,
            @RequestParam int mes
    ) {
        return service.consultarMes(idAgencia, ano, mes);
    }

    /** Consulta el estado y los movimientos contables de una fecha. */
    @GetMapping
    public CierreDiarioResumenDTO consultar(
            @RequestParam Integer idAgencia,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha
    ) {
        return service.consultar(idAgencia, fecha);
    }

    /** Consulta el informe formal del día para impresión y exportación. */
    @GetMapping("/informe")
    public CierreDiarioInformeDTO consultarInforme(
            @RequestParam Integer idAgencia,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha
    ) {
        return service.consultarInforme(idAgencia, fecha);
    }

    /** Ejecuta el cierre sin modificar los estados de los auxiliares. */
    @Transactional
    @PostMapping("/cerrar")
    public CierreDiarioResumenDTO cerrar(
            @RequestBody CierreDiarioRequestDTO dto,
            HttpServletRequest request
    ) {
        CierreDiarioResumenDTO resumen = service.cerrar(
                dto.idAgencia(),
                dto.fecha(),
                request
        );
        registrarAuditoria(resumen, "CERRAR DIA CONTABLE", "ABIERTO -> CERRADO", null, request);
        return resumen;
    }

    /** Reabre un día con justificación, permisos y validación de períodos. */
    @Transactional
    @PostMapping("/reabrir")
    public CierreDiarioResumenDTO reabrir(
            @RequestBody CierreDiarioRequestDTO dto,
            HttpServletRequest request
    ) {
        CierreDiarioResumenDTO resumen = service.reabrir(
                dto.idAgencia(),
                dto.fecha(),
                dto.justificacion(),
                request
        );
        registrarAuditoria(resumen, "REABRIR DIA CONTABLE", "CERRADO -> ABIERTO", dto.justificacion().trim(), request);
        return resumen;
    }
    /** Registra únicamente operaciones confirmadas de cierre y reapertura. */
    private void registrarAuditoria(CierreDiarioResumenDTO resumen, String accion,
                                     String estado, String motivo, HttpServletRequest request) {
        var agencia = agencias.findById(resumen.idAgencia()).orElseThrow();
        String descripcion = "Agencia=" + agencia.getCodigoAgencia() + " - " + agencia.getNombreAgencia()
                + " | Fecha contable=" + resumen.fecha()
                + " | Estado=" + estado
                + " | Comprobantes=" + resumen.cantidadComprobantes()
                + " | Movimientos=" + resumen.cantidadMovimientos()
                + " | Debitos=" + resumen.totalDebitos().toPlainString()
                + " | Creditos=" + resumen.totalCreditos().toPlainString()
                + " | Diferencia=" + resumen.diferencia().toPlainString();
        if (motivo != null) {
            descripcion += " | Justificacion=" + motivo;
        }
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD", accion, descripcion, request);
    }
}
