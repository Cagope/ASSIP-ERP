package co.assip.erp.cdat.informes.simulador_cdat;

import co.assip.erp.cdat.informes.simulador_cdat.dto.CdatSimuladorEntradaDTO;
import co.assip.erp.cdat.informes.simulador_cdat.dto.CdatSimuladorPreviewDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/cdat/informes/simulador-cdat")
@RequiredArgsConstructor
public class CdatSimuladorController {

    private static final String PERMISO =
            "CDAT_SIMULADOR_VIEW";

    private final CdatSimuladorService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping("/cuentas-ahorro")
    public List<Map<String, Object>> buscarCuentasAhorro(
            @RequestParam(required = false) String documento,
            @RequestParam(required = false) String nombres,
            @RequestParam(required = false) String primerApellido,
            @RequestParam(required = false) String segundoApellido,
            HttpServletRequest request
    ) {

        validarAcceso();

        Integer idAgencia =
                usuarioSesionService.agenciaPrincipal();

        List<Map<String, Object>> resultado = service.buscarCuentasAhorro(
                documento,
                nombres,
                primerApellido,
                segundoApellido,
                idAgencia
        );

        String descripcion = "BUSCAR CUENTAS PARA SIMULADOR CDAT: documento=" + filtro(documento)
                + "; nombres=" + filtro(nombres)
                + "; primer apellido=" + filtro(primerApellido)
                + "; segundo apellido=" + filtro(segundoApellido)
                + "; resultados=" + resultado.size() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "BUSCAR CUENTAS PARA SIMULADOR CDAT",
                descripcion,
                request
        );

        return resultado;
    }

    @PostMapping("/preview")
    public CdatSimuladorPreviewDTO preview(
            @RequestBody CdatSimuladorEntradaDTO input,
            HttpServletRequest request
    ) {

        validarAcceso();

        Integer idAgencia =
                usuarioSesionService.agenciaPrincipal();

        CdatSimuladorPreviewDTO resultado = service.generarPreview(
                input,
                idAgencia
        );

        String descripcion = "GENERAR SIMULACION CDAT: capital=" + resultado.getCapital()
                + "; tasa nominal anual=" + resultado.getTasaNominalAnual()
                + "; fecha apertura=" + resultado.getFechaApertura()
                + "; fecha vencimiento=" + resultado.getFechaVencimiento()
                + "; plazo meses=" + resultado.getPlazoMeses()
                + "; forma pago interés=" + resultado.getFormaPagoInteres()
                + "; aplica retención=" + Boolean.TRUE.equals(input.getAplicaRetencion())
                + "; interés bruto=" + resultado.getTotalInteresBruto()
                + "; retención=" + resultado.getTotalRetencion()
                + "; interés neto=" + resultado.getTotalInteresNeto()
                + "; pago cliente=" + resultado.getTotalPagoCliente()
                + "; valor al vencimiento=" + resultado.getValorAlVencimiento() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "GENERAR SIMULACION CDAT",
                descripcion,
                request
        );

        return resultado;
    }

    @PostMapping("/auditoria/{formato}")
    public void auditarExportacion(
            @PathVariable String formato,
            @RequestBody CdatSimuladorEntradaDTO input,
            HttpServletRequest request
    ) {
        validarAcceso();
        if (!"EXCEL".equals(formato) && !"IMPRESION".equals(formato)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Formato inválido");
        }
        CdatSimuladorPreviewDTO resultado = service.generarPreview(
                input, usuarioSesionService.agenciaPrincipal());
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(), "CDAT",
                "EXPORTAR " + formato + " SIMULACION CDAT",
                "Capital=" + resultado.getCapital()
                        + " | Tasa nominal anual=" + resultado.getTasaNominalAnual()
                        + " | Apertura=" + resultado.getFechaApertura()
                        + " | Vencimiento=" + resultado.getFechaVencimiento()
                        + " | Plazo meses=" + resultado.getPlazoMeses()
                        + " | Forma de pago=" + resultado.getFormaPagoInteres()
                        + " | Aplica retención=" + input.getAplicaRetencion(),
                request);
    }

    private String filtro(String valor) {
        return valor == null || valor.isBlank() ? "TODOS" : valor.trim();
    }

    private void validarAcceso() {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO
        );
    }
}