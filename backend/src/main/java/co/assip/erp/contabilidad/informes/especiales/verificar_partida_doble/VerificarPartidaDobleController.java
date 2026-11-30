package co.assip.erp.contabilidad.informes.especiales.verificar_partida_doble;

import co.assip.erp.contabilidad.informes.especiales.verificar_partida_doble.dto.VerificarPartidaDobleResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import java.time.LocalDate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.contabilidad.informes.balances.balance_detallado_mensual.BalanceDetalladoMensualRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Consulta de partida doble con permiso de informes especiales y control de agencia. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/especiales/verificar-partida-doble")
public class VerificarPartidaDobleController {
    private static final String PERMISO = "CONTABILIDAD_INFORMES_ESPECIALES_VIEW";
    private final VerificarPartidaDobleService service;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final BalanceDetalladoMensualRepository balanceRepository;

    /** Valida usuario, permiso y agencia antes de ejecutar la verificación. */
    @GetMapping
    public VerificarPartidaDobleResponseDTO consultar(
            @RequestParam Integer idAgencia,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicial,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFinal,
            HttpServletRequest request
    ) {
        validarAcceso(idAgencia);
        var resultado = service.consultar(idAgencia, fechaInicial, fechaFinal);
        registrar(resultado, "CONSULTAR VERIFICAR PARTIDA DOBLE", "", request);
        return resultado;
    }

    private void validarAcceso(Integer idAgencia) {
        Integer idUsuario = usuarioSesionService.idUsuario();
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException("El usuario autenticado no está activo."));
        accessValidator.validarAcceso(usuario, PERMISO);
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
        registrar(service.consultar(idAgencia, fechaInicial, fechaFinal),
                "EXPORTAR VERIFICAR PARTIDA DOBLE", " | Formato=EXCEL", request);
    }

    private void registrar(VerificarPartidaDobleResponseDTO r, String accion,
            String detalle, HttpServletRequest request) {
        String agencia = r.idAgencia() == 1 ? "00 - CONSOLIDADO INSTITUCIONAL" :
                balanceRepository.listarAgencias().stream()
                    .filter(a -> a.idAgencia().equals(r.idAgencia()))
                    .map(a -> a.codigo() + " - " + a.nombre()).findFirst().orElse("SIN IDENTIFICAR");
        String descripcion = "Agencia=" + agencia + " | Desde=" + r.fechaInicial()
                + " | Hasta=" + r.fechaFinal() + " | Comprobantes=" + r.cantidadComprobantes()
                + " | Cuadrados=" + r.cantidadCuadrados() + " | Descuadrados=" + r.cantidadDescuadrados()
                + " | Debitos=" + r.totalDebitos().toPlainString()
                + " | Creditos=" + r.totalCreditos().toPlainString()
                + " | Diferencia=" + r.diferencia().toPlainString();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CONTABILIDAD", accion,
                descripcion + detalle, request);
    }
}
