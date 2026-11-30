
package co.assip.erp.contabilidad.informes.especiales.resumen_diario_detallado;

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

/**
 * Expone el informe especial Resumen diario detallado.
 * Verifica el permiso funcional y el acceso a la agencia
 * antes de consultar los movimientos contables.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/especiales/resumen-diario-detallado")
public class ResumenDiarioDetalladoController {

    private static final String PERMISO_CONSULTAR =
            "CONTABILIDAD_INFORMES_ESPECIALES_VIEW";

    private final ResumenDiarioDetalladoService service;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final co.assip.erp.contabilidad.informes.balances.balance_detallado_mensual.BalanceDetalladoMensualRepository balanceRepository;

    /**
     * Consulta los movimientos de una agencia y período.
     * Devuelve el detalle por fecha con subtotales y totales generales.
     */
    @GetMapping
    public ResumenDiarioDetalladoService.Resultado consultar(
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

        var resultado = service.consultar(
                idAgencia,
                fechaInicial,
                fechaFinal
        );
        registrar(resultado, "CONSULTAR RESUMEN DIARIO DETALLADO", "", request);
        return resultado;
    }

    /**
     * Comprueba que el usuario esté activo y tenga el permiso funcional.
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
        var resultado = service.consultar(idAgencia, fechaInicial, fechaFinal);
        registrar(resultado, "EXPORTAR RESUMEN DIARIO DETALLADO", " | Formato=EXCEL", request);
    }

    private void registrar(ResumenDiarioDetalladoService.Resultado r, String accion,
                           String detalle, HttpServletRequest request) {
        String agencia = r.idAgencia() == 1 ? "00 - CONSOLIDADO INSTITUCIONAL" :
                balanceRepository.listarAgencias().stream()
                        .filter(a -> a.idAgencia().equals(r.idAgencia()))
                        .map(a -> a.codigo() + " - " + a.nombre()).findFirst().orElse("SIN IDENTIFICAR");
        String descripcion = "Agencia=" + agencia + " | Desde=" + r.fechaInicial()
                + " | Hasta=" + r.fechaFinal() + " | Movimientos=" + r.cantidadMovimientos()
                + " | Dias=" + r.dias().size() + " | Debitos=" + r.totalDebitos().toPlainString()
                + " | Creditos=" + r.totalCreditos().toPlainString()
                + " | Diferencia=" + r.diferencia().toPlainString();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CONTABILIDAD",
                accion, descripcion + detalle, request);
    }
}
