package co.assip.erp.cdat.informes.movimientos_diarios;

import co.assip.erp.cdat.informes.movimientos_diarios.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.util.*;
import java.math.BigDecimal;

@RestController
@RequestMapping("/cdat/informes/movimientos-diarios")
@RequiredArgsConstructor
public class CdatMovimientosDiariosController {
    private final CdatMovimientosDiariosService service;
    private final CdatMovimientosDiariosPdfService pdf;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private void validar() {
        Usuario u=new Usuario(); u.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(u,"CDAT_INFORMES_VIEW");
    }
    @GetMapping("/agencias")
    public List<Map<String,Object>> agencias() { validar(); return service.agencias(); }
    @PostMapping("/consultar")
    public CdatMovimientosDiariosResponseDTO consultar(@RequestBody CdatMovimientosDiariosRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r);
        registrar(resultado,"CONSULTAR MOVIMIENTOS DIARIOS CDAT",http); return resultado;
    }
    @PostMapping("/pdf")
    public ResponseEntity<byte[]> pdf(@RequestBody CdatMovimientosDiariosRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r); byte[] bytes=pdf.generar(resultado);
        registrar(resultado,"GENERAR PDF MOVIMIENTOS DIARIOS CDAT",http);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header("Content-Disposition","attachment; filename=movimientos_diarios_cdat.pdf").body(bytes);
    }
    private void registrar(CdatMovimientosDiariosResponseDTO r,String accion,HttpServletRequest http) {
        var s=r.solicitud();
        String agencia=s.idAgencia()==null?"TODAS AUTORIZADAS":service.agencias().stream().filter(a->s.idAgencia().equals(((Number)a.get("id_agencia")).intValue())).map(a->a.get("codigo_agencia").toString()).findFirst().orElse("AUTORIZADA");
        String d="Movimientos="+r.actual().size()+" | Agencia="+agencia+" | Desde="+s.desde()+" | Hasta="+s.hasta()+" | CDAT="+r.actual().stream().map(x->x.get("id_cuenta_cdat")).distinct().count();
        for(String k:List.of("debitos","creditos","neto")) d+=" | "+k+"="+r.actual().stream().map(x->new BigDecimal(x.get(k).toString())).reduce(BigDecimal.ZERO,BigDecimal::add);
        logEventoService.registrarEvento(sesion.idUsuario(),"CDAT",accion,d,http);
    }
}
