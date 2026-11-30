
package co.assip.erp.contabilidad.informes.auxiliares.auxiliar_cuentas;

import co.assip.erp.contabilidad.informes.auxiliares.auxiliar_cuentas.dto.AuxiliarCuentasFiltroDTO;
import co.assip.erp.contabilidad.informes.auxiliares.auxiliar_cuentas.dto.AuxiliarCuentasResponseDTO;
import co.assip.erp.general.agencia.AgenciaRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDate;

/**
 * Expone el informe de auxiliares contables por rango de cuentas.
 * Valida el permiso funcional y la agencia antes de consultar.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/auxiliares/cuentas")
public class AuxiliarCuentasController {
    private static final String PERMISO_CONSULTAR = "CONTABILIDAD_AUXILIAR_CUENTAS_VIEW";
    private static final String PERMISO_CONSOLIDADO = "CONTABILIDAD_AUXILIAR_CUENTAS_CONSOLIDADO_VIEW";
    private final AuxiliarCuentasService service;
    private final AuxiliarCuentasRepository repository;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final AgenciaRepository agencias;
    private final LogEventoService logEventoService;

    /**
     * Genera el informe con saldos iniciales, movimientos y saldos finales.
     * Verifica el acceso antes de ejecutar la consulta.
     */
    @GetMapping
    public AuxiliarCuentasResponseDTO consultar(
            @RequestParam Integer idAgencia,
            @RequestParam String cuentaInicial,
            @RequestParam String cuentaFinal,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaInicial,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaFinal,
            HttpServletRequest request
    ) {
        boolean consolidado = validarAcceso(idAgencia);
        AuxiliarCuentasFiltroDTO filtros = new AuxiliarCuentasFiltroDTO(
                idAgencia,
                cuentaInicial,
                cuentaFinal,
                fechaInicial,
                fechaFinal
        );
        AuxiliarCuentasResponseDTO informe = service.generar(filtros, consolidado);
        var agencia = agencias.findById(idAgencia).orElseThrow();
        long movimientos = informe.cuentas().stream()
                .mapToLong(cuenta -> cuenta.movimientos().size())
                .sum();
        String descripcion = "Agencia=" + (consolidado ? "00 - CONSOLIDADO INSTITUCIONAL"
                : agencia.getCodigoAgencia() + " - " + agencia.getNombreAgencia())
                + " | Cuenta inicial=" + informe.cuentaInicial()
                + " | Cuenta final=" + informe.cuentaFinal()
                + " | Fecha inicial=" + informe.fechaInicial()
                + " | Fecha final=" + informe.fechaFinal()
                + " | Cuentas=" + informe.cuentas().size()
                + " | Movimientos=" + movimientos;
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),
                "CONTABILIDAD", "CONSULTAR AUXILIAR POR CUENTAS", descripcion, request);
        return informe;
    }

    /** Autocompletado institucional, sin generar eventos de auditoría. */
    @GetMapping("/buscar-consolidado")
    public java.util.List<AuxiliarCuentasRepository.CuentaAuxiliar> buscarConsolidado(
            @RequestParam Integer idAgencia, @RequestParam String q) {
        if (!validarAcceso(idAgencia)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }
        return q.trim().length() < 2 ? java.util.List.of()
                : repository.buscarConsolidado(q.trim());
    }

    /**
     * Comprueba que el usuario esté activo y tenga el permiso requerido.
     * Restringe la consulta a las agencias autorizadas en su sesión.
     */
    private boolean validarAcceso(Integer idAgencia) {
        Integer idUsuario = usuarioSesionService.idUsuario();
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException(
                        "El usuario autenticado no está activo."
                ));
        accessValidator.validarAcceso(usuario, PERMISO_CONSULTAR);
        var agencia = agencias.findById(idAgencia).orElseThrow(() ->
                new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.BAD_REQUEST, "Agencia inexistente."));
        boolean consolidado = "00".equals(agencia.getCodigoAgencia().trim());
        if (consolidado) {
            accessValidator.validarAcceso(usuario, PERMISO_CONSOLIDADO);
        } else {
            usuarioSesionService.validarAgencia(idAgencia);
        }
        return consolidado;
    }
}
