package co.assip.erp.contabilidad.informes.especiales.comprobante_resumen;

import co.assip.erp.contabilidad.informes.especiales.comprobante_resumen.dto.ComprobanteResumenResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import java.time.LocalDate;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import org.springframework.web.bind.annotation.PostMapping;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/especiales/comprobante-resumen")
public class ComprobanteResumenController {
    private static final String PERMISO = "CONTABILIDAD_INFORMES_ESPECIALES_VIEW";
    private final ComprobanteResumenService service;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final ComprobanteResumenRepository repository;
    private final LogEventoService logEventoService;

    /** Autoriza la consulta por permiso funcional y por agencia de sesión. */
    @GetMapping
    public ComprobanteResumenResponseDTO consultar(
            @RequestParam Integer idAgencia,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicial,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFinal, HttpServletRequest request
    ) {
        autorizar(idAgencia);
        var resultado = service.consultar(idAgencia, fechaInicial, fechaFinal);
        registrar(resultado, "CONSULTAR COMPROBANTE RESUMEN", "", request);
        return resultado;
    }

    @PostMapping("/auditoria-excel")
    public void auditoriaExcel(@RequestParam Integer idAgencia,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicial,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFinal,
            HttpServletRequest request) {
        autorizar(idAgencia);
        var resultado = service.consultar(idAgencia, fechaInicial, fechaFinal);
        registrar(resultado, "EXPORTAR COMPROBANTE RESUMEN", " | Formato=EXCEL", request);
    }

    private void autorizar(Integer idAgencia) {
        Integer idUsuario = usuarioSesionService.idUsuario();
        var usuario = usuarioRepository.findById(idUsuario)
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException("El usuario autenticado no está activo."));
        accessValidator.validarAcceso(usuario, PERMISO);
        if (idAgencia == 1) {
            accessValidator.validarAcceso(usuario, "CONTABILIDAD_BALANCE_DETALLADO_MENSUAL_CONSOLIDADO_VIEW");
        } else {
            usuarioSesionService.validarAgencia(idAgencia);
        }
    }

    private void registrar(ComprobanteResumenResponseDTO r, String accion, String detalle,
                           HttpServletRequest request) {
        var agencia = r.idAgencia() == 1 ? new ComprobanteResumenRepository.Agencia("00", "CONSOLIDADO INSTITUCIONAL")
                : repository.agencia(r.idAgencia());
        String descripcion = "Agencia=" + agencia.codigo() + " - " + agencia.nombre()
                + " | Desde=" + r.fechaInicial() + " | Hasta=" + r.fechaFinal()
                + " | Cuentas=" + r.cantidadCuentas() + " | Debitos=" + r.totalDebitos().toPlainString()
                + " | Creditos=" + r.totalCreditos().toPlainString()
                + " | Diferencia=" + r.totalDebitos().subtract(r.totalCreditos()).toPlainString();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CONTABILIDAD", accion,
                descripcion + detalle, request);
    }
}
