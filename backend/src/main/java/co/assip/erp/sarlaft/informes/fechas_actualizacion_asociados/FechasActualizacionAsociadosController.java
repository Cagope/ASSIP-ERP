package co.assip.erp.sarlaft.informes.fechas_actualizacion_asociados;

import co.assip.erp.sarlaft.informes.fechas_actualizacion_asociados.dto.InformeFechasActualizacionAsociadosDTO;
import co.assip.erp.sarlaft.informes.fechas_actualizacion_asociados.dto.InformeFechasActualizacionAsociadosDTO.*;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/sarlaft/informes/fechas-actualizacion-asociados")
public class FechasActualizacionAsociadosController {
    private final FechasActualizacionAsociadosService service;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        acceso.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
    }

    @GetMapping("/agencias")
    public List<Agencia> agencias() {
        validar();
        return service.agencias();
    }

    @GetMapping("/periodos")
    public List<LocalDate> periodos(@RequestParam Integer idAgencia) {
        validar();
        return service.periodos(idAgencia);
    }

    @PostMapping
    public InformeFechasActualizacionAsociadosDTO consultar(@RequestBody Solicitud q, HttpServletRequest request) {
        validar();
        var r = service.consultar(q);
        var s = r.resumen();
        String agencia = q.idAgencia() == 0 ? "TODAS AUTORIZADAS" : service.agencias().stream()
                .filter(a -> a.id().equals(q.idAgencia())).map(a -> a.codigo() + " - " + a.nombre())
                .findFirst().orElse("NO IDENTIFICADA");
        log.registrarEvento(sesion.idUsuario(), "SARLAFT", "CONSULTAR FECHAS DE ACTUALIZACION DE ASOCIADOS",
                "Agencia=" + agencia + " | Fecha corte=" + r.fechaCorte()
                + " | Fecha consulta=" + r.fechaConsulta() + " | Registros=" + s.totalAsociados()
                + " | Actualizados=" + s.actualizados() + " | Desactualizados=" + s.desactualizados()
                + " | Sin fecha=" + s.sinFecha() + " | Fecha futura=" + s.fechaFutura(), request);
        return r;
    }
}
