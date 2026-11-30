package co.assip.erp.consultas.saldos_consolidados_edad;

import co.assip.erp.consultas.saldos_consolidados_edad.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/consultas/saldos-consolidados-edad")
@RequiredArgsConstructor
public class SaldosConsolidadosEdadController {
    private final SaldosConsolidadosEdadService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService usuarioSesionService;
    private final LogEventoService logEventoService;

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario,"GERENCIA_SALDOS_CONSOLIDADOS_EDAD_VIEW");
    }

    @GetMapping("/agencias")
    public List<SaldosConsolidadosEdadRepository.Agencia> agencias() {
        validar();
        return service.agencias();
    }

    @PostMapping("/consultar")
    public SaldosConsolidadosEdadResponseDTO consultar(@RequestBody SaldosConsolidadosEdadRequestDTO request,HttpServletRequest http) {
        return ejecutar(request,http,"CONSULTAR SALDOS CONSOLIDADOS POR EDAD");
    }

    @PostMapping("/exportar")
    public SaldosConsolidadosEdadResponseDTO exportar(@RequestBody SaldosConsolidadosEdadRequestDTO request,HttpServletRequest http) {
        return ejecutar(request,http,"EXPORTAR SALDOS CONSOLIDADOS POR EDAD");
    }

    private SaldosConsolidadosEdadResponseDTO ejecutar(SaldosConsolidadosEdadRequestDTO request,HttpServletRequest http,String accion) {
        validar();
        var respuesta = service.consultar(request);
        var r = respuesta.resumen();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),"GERENCIA",accion,
            "Corte="+respuesta.fechaCorte()+" | Agencias="+respuesta.agencias()+" | Asociados="+r.asociados()
            +" | Aportes="+r.aportes()+" | Demás ahorros="+r.demasAhorros()+" | CDAT="+r.cdats()+" | Cartera="+r.cartera(),http);
        return respuesta;
    }
}
