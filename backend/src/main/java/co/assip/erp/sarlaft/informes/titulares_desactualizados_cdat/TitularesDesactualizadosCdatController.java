package co.assip.erp.sarlaft.informes.titulares_desactualizados_cdat;

import co.assip.erp.sarlaft.informes.titulares_desactualizados_cdat.dto.InformeTitularesDesactualizadosCdatDTO;
import co.assip.erp.sarlaft.informes.titulares_desactualizados_cdat.dto.InformeTitularesDesactualizadosCdatDTO.Agencia;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/sarlaft/informes/titulares-desactualizados-cdat")
public class TitularesDesactualizadosCdatController {
    private final TitularesDesactualizadosCdatService service;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;

    public record Solicitud(Integer idAgencia, String estado) {}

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

    @PostMapping
    public List<InformeTitularesDesactualizadosCdatDTO> consultar(@RequestBody Solicitud solicitud, HttpServletRequest request) {
        validar();
        int id = solicitud.idAgencia() == null ? 0 : solicitud.idAgencia();
        String estado = solicitud.estado() == null ? "TODOS" : solicitud.estado();
        LocalDate fecha = LocalDate.now();
        var resultado = service.consultar(id, estado, fecha);
        String agencia = id == 0 ? "TODAS AUTORIZADAS" : service.agencias().stream()
                .filter(a -> a.id().equals(id)).map(Agencia::codigo).findFirst().orElseThrow();
        log.registrarEvento(sesion.idUsuario(), "SARLAFT", "CONSULTAR TITULARES DESACTUALIZADOS EN CDAT",
                "Agencia=" + agencia + " | Fecha consulta=" + fecha + " | Estado=" + estado
                        + " | Registros=" + resultado.size(), request);
        return resultado;
    }
}
