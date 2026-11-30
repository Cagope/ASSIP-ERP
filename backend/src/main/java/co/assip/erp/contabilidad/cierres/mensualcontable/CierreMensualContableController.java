package co.assip.erp.contabilidad.cierres.mensualcontable;

import co.assip.erp.contabilidad.cierres.mensualcontable.dto.CierreMensualContableDetalleCuentaDTO;
import co.assip.erp.contabilidad.cierres.mensualcontable.dto.CierreMensualContableResumenDTO;
import co.assip.erp.general.agencia.AgenciaRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Expone las consultas y la confirmación del cierre mensual contable.
 * La autorización, el alcance de agencia y las validaciones
 * financieras se realizan en el servicio.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/cierres/mensualcontable")
public class CierreMensualContableController {

    private final CierreMensualContableService service;
    private final AgenciaRepository agencias;
    private final UsuarioSesionService sesion;
    private final LogEventoService logEventoService;

    /**
     * Consulta el estado del período, las validaciones,
     * los días pendientes y los totales de la consolidación.
     */
    @GetMapping("/resumen")
    public ResponseEntity<CierreMensualContableResumenDTO> consultarResumen(
            @RequestParam Integer idAgencia,
            @RequestParam int ano,
            @RequestParam int mes
    ) {
        return ResponseEntity.ok(
                service.consultar(idAgencia, ano, mes)
        );
    }

    /**
     * Consulta los saldos anteriores, movimientos del mes
     * y saldos acumulados por cuenta contable.
     */
    @GetMapping("/detalle")
    public ResponseEntity<List<CierreMensualContableDetalleCuentaDTO>> consultarDetalle(
            @RequestParam Integer idAgencia,
            @RequestParam int ano,
            @RequestParam int mes
    ) {
        return ResponseEntity.ok(
                service.consultarDetalle(idAgencia, ano, mes)
        );
    }

    /**
     * Confirma el cierre mensual contable.
     * El servicio valida el período, consolida los saldos,
     * registra el cierre y actualiza su estado en una transacción.
     */
    @Transactional
    @PostMapping("/cerrar")
    public ResponseEntity<CierreMensualContableResumenDTO> cerrar(
            @RequestParam Integer idAgencia,
            @RequestParam int ano,
            @RequestParam int mes,
            HttpServletRequest request
    ) {
        var resumen = service.cerrar(idAgencia, ano, mes);
        registrarAuditoria(resumen, "CERRAR MES CONTABLE", "ABIERTO -> CERRADO", null, request);
        return ResponseEntity.ok(resumen);
    }
    /** Reabre un período cerrado con justificación obligatoria y auditoría. */
    @Transactional
    @PostMapping("/reabrir")
    public ResponseEntity<CierreMensualContableResumenDTO> reabrir(
            @RequestParam Integer idAgencia,
            @RequestParam int ano,
            @RequestParam int mes,
            @RequestParam String justificacion,
            HttpServletRequest request
    ) {
        var resumen = service.reabrir(idAgencia, ano, mes, justificacion);
        registrarAuditoria(resumen, "REABRIR MES CONTABLE", "CERRADO -> ABIERTO", justificacion.trim(), request);
        return ResponseEntity.ok(resumen);
    }
    /** Registra exclusivamente las operaciones mensuales confirmadas. */
    private void registrarAuditoria(
            CierreMensualContableResumenDTO resumen,
            String accion,
            String estado,
            String motivo,
            HttpServletRequest request
    ) {
        var agencia = agencias.findById(resumen.idAgencia()).orElseThrow();
        String descripcion = "Agencia=" + agencia.getCodigoAgencia() + " - " + agencia.getNombreAgencia()
                + " | Periodo=" + String.format(java.util.Locale.ROOT, "%04d-%02d", resumen.ano(), resumen.mes())
                + " | Estado=" + estado
                + " | Dias del mes=" + resumen.cantidadDiasMes()
                + " | Dias cerrados=" + resumen.cantidadDiasCerrados()
                + " | Dias pendientes=" + resumen.cantidadDiasPendientes()
                + " | Cuentas=" + resumen.cantidadCuentas()
                + " | Movimientos=" + resumen.cantidadMovimientos()
                + " | Debitos mes=" + resumen.totalDebitoMes().toPlainString()
                + " | Creditos mes=" + resumen.totalCreditoMes().toPlainString()
                + " | Debitos acumulados=" + resumen.totalDebitoAcumulado().toPlainString()
                + " | Creditos acumulados=" + resumen.totalCreditoAcumulado().toPlainString()
                + " | Diferencia mes=" + resumen.diferenciaMes().toPlainString();
        if (motivo != null) {
            descripcion += " | Justificacion=" + motivo;
        }
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD", accion, descripcion, request);
    }
}
