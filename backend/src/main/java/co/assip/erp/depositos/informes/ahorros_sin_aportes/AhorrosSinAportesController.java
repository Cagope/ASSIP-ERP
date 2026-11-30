package co.assip.erp.depositos.informes.ahorros_sin_aportes;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/depositos/informes/ahorros-sin-aportes")
public class AhorrosSinAportesController {
    private final AhorrosSinAportesRepository repository;
    private final AhorrosSinAportesService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService usuarioSesionService;
    private final LogEventoService logEventoService;

    public record Filtros(Integer agencia, String fechaCorte, String codigoForma) {}

    private List<Integer> agencias(Integer agencia) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario,"DEPOSITOS_INFORMES_VIEW");
        List<Integer> ids = SecurityUtils.getAgencias();
        if (ids.isEmpty() || (agencia != null && agencia != 0 && !ids.contains(agencia))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Agencia no autorizada");
        }
        return agencia == null || agencia == 0 ? ids : List.of(agencia);
    }

    @GetMapping("/filtros")
    public Map<String,Object> filtros() {
        var ids = agencias(0);
        return Map.of("agencias",repository.agencias(ids),"formas",repository.formas(ids));
    }

    @PostMapping("/consultar")
    public Map<String,Object> consultar(@RequestBody Filtros f, HttpServletRequest req) {
        return ejecutar(f,req,"CONSULTAR");
    }

    @PostMapping("/exportar")
    public Map<String,Object> exportar(@RequestBody Filtros f, HttpServletRequest req) {
        return ejecutar(f,req,"EXPORTAR");
    }

    private Map<String,Object> ejecutar(Filtros f,HttpServletRequest req,String accion) {
        var ids = agencias(f.agencia());
        String fecha;
        try { fecha = LocalDate.parse(f.fechaCorte()).toString(); }
        catch (RuntimeException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Fecha de corte inválida"); }
        String forma = f.codigoForma() == null ? "0" : f.codigoForma();
        if (!forma.equals("0") && (forma.equals("01") || repository.formas(ids).stream().noneMatch(x -> forma.equals(x.get("codigo"))))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Forma de ahorro inválida");
        }
        var r = service.consultar(fecha,ids,forma);
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),"DEPOSITOS",accion+" AHORROS SIN APORTES",
                "Fecha corte="+fecha+"; Agencias="+r.get("agencias")+"; Forma="+(forma.equals("0")?"TODAS":forma)+"; Resumen="+r.get("resumen"),req);
        return r;
    }
}
