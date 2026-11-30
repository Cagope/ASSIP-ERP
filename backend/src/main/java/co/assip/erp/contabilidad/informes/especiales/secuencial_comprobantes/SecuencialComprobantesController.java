
package co.assip.erp.contabilidad.informes.especiales.secuencial_comprobantes;

import co.assip.erp.contabilidad.informes.especiales.secuencial_comprobantes.dto.SecuencialComprobantesFiltroDTO;
import co.assip.erp.contabilidad.informes.especiales.secuencial_comprobantes.dto.SecuencialComprobantesResponseDTO;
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
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.contabilidad.informes.balances.balance_detallado_mensual.BalanceDetalladoMensualRepository;

/**
 * Expone el informe especial Secuencial de comprobantes.
 * Verifica el permiso funcional y el acceso a la agencia
 * antes de ejecutar las consultas contables.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/especiales/secuencial-comprobantes")
public class SecuencialComprobantesController {
    private static final String PERMISO_CONSULTAR =
            "CONTABILIDAD_INFORMES_ESPECIALES_VIEW";
    private final SecuencialComprobantesService service;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final BalanceDetalladoMensualRepository balanceRepository;

    /**
     * Consulta el secuencial de comprobantes por agencia y período.
     * Valida el acceso antes de obtener los comprobantes consolidados.
     */
    @GetMapping
    public SecuencialComprobantesResponseDTO consultar(
            @RequestParam Integer idAgencia,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaInicial,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaFinal,
            HttpServletRequest request
    ) {
        validarAcceso(idAgencia);
        SecuencialComprobantesFiltroDTO filtro =
                new SecuencialComprobantesFiltroDTO(
                        idAgencia,
                        fechaInicial,
                        fechaFinal
                );
        var resultado = service.consultar(filtro);
        registrar(resultado, "CONSULTAR SECUENCIAL DE COMPROBANTES", "", request);
        return resultado;
    }

    /**
     * Comprueba que el usuario esté activo y tenga el permiso requerido.
     * Restringe la consulta a las agencias autorizadas en su sesión.
     */
    private void validarAcceso(Integer idAgencia) {
        Integer idUsuario = usuarioSesionService.idUsuario();
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException(
                        "El usuario autenticado no está activo."
                ));
        accessValidator.validarAcceso(
                usuario,
                PERMISO_CONSULTAR
        );
        if (Integer.valueOf(1).equals(idAgencia)) {
            accessValidator.validarAcceso(usuario, "CONTABILIDAD_BALANCE_DETALLADO_MENSUAL_CONSOLIDADO_VIEW");
        } else {
            usuarioSesionService.validarAgencia(idAgencia);
        }
    }
    @PostMapping("/auditoria-excel")
    public void auditoriaExcel(@RequestParam Integer idAgencia,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicial,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFinal,
            HttpServletRequest request) {
        validarAcceso(idAgencia);
        var resultado = service.consultar(new SecuencialComprobantesFiltroDTO(idAgencia, fechaInicial, fechaFinal));
        registrar(resultado, "EXPORTAR SECUENCIAL DE COMPROBANTES", " | Formato=EXCEL", request);
    }

    private void registrar(SecuencialComprobantesResponseDTO r, String accion,
                           String detalle, HttpServletRequest request) {
        String agencia = r.idAgencia() == 1 ? "00 - CONSOLIDADO INSTITUCIONAL" :
                balanceRepository.listarAgencias().stream()
                        .filter(a -> a.idAgencia().equals(r.idAgencia()))
                        .map(a -> a.codigo() + " - " + a.nombre()).findFirst().orElse("SIN IDENTIFICAR");
        String descripcion = "Agencia=" + agencia + " | Desde=" + r.fechaInicial()
                + " | Hasta=" + r.fechaFinal() + " | Comprobantes=" + r.filas().size()
                + " | Debitos=" + r.totalDebitos().toPlainString()
                + " | Creditos=" + r.totalCreditos().toPlainString()
                + " | Diferencia=" + r.diferencia().toPlainString();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CONTABILIDAD",
                accion, descripcion + detalle, request);
    }
}
