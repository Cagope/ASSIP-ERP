package co.assip.erp.depositos.informes.saldos;

import co.assip.erp.depositos.informes.saldos.dto.SaldosCorteItemDTO;
import co.assip.erp.depositos.informes.saldos.dto.SaldosCorteResumenDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.util.Map;

@RestController
@RequestMapping("/depositos/informes/saldos")
public class SaldosCorteController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final SaldosCorteService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    public SaldosCorteController(
            SaldosCorteService service,
            UsuarioSesionService usuarioSesionService,
            AccessValidator accessValidator,
            LogEventoService logEventoService
    ) {
        this.service = service;
        this.usuarioSesionService = usuarioSesionService;
        this.accessValidator = accessValidator;
        this.logEventoService = logEventoService;
    }

    @PostMapping("/corte")
    public Map<String, Object> consultar(
            @RequestBody Map<String, Object> filtros,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        String agencia =
                filtros.getOrDefault("agencia", "0").toString();

        String fechaCorte =
                filtros.get("fechaCorte").toString();

        String codigoForma = filtros.getOrDefault("codigoForma", "0").toString();
        List<Integer> agencias = SecurityUtils.getAgencias();
        if (agencias.isEmpty() || (!"0".equals(agencia) && !agencias.contains(Integer.valueOf(agencia)))) {
            throw new SecurityException("Agencia no autorizada.");
        }

        List<SaldosCorteItemDTO> datos =
                service.consultar(
                        fechaCorte,
                        agencia, codigoForma, agencias
                );

        SaldosCorteResumenDTO resumen =
                service.resumen(datos);

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                "CONSULTAR SALDOS A CORTE",
                "CONSULTA SALDOS A CORTE: fecha corte=" + fechaCorte
                        + "; filtro agencia=" + ("0".equals(agencia) ? "TODAS LAS AUTORIZADAS" : datos.stream().findFirst().map(SaldosCorteItemDTO::getCodigoAgencia).orElse("ID " + agencia))
                        + "; forma=" + ("0".equals(codigoForma) ? "TODAS" : codigoForma)
                        + "; registros devueltos=" + datos.size(),
                httpRequest
        );

        return Map.of(
                "resumen", resumen,
                "items", datos,
                "resumenAgencias", service.resumenPorAgencia(datos)
        );
    }

    private void validarAcceso() {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO_VIEW
        );
    }
}