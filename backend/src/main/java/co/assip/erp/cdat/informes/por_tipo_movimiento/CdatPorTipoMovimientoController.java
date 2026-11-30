package co.assip.erp.cdat.informes.por_tipo_movimiento;

import co.assip.erp.cdat.informes.por_tipo_movimiento.dto.*;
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
@RequestMapping("/cdat/informes/por-tipo-movimiento")
@RequiredArgsConstructor
public class CdatPorTipoMovimientoController {
    private final CdatPorTipoMovimientoService service;
    private final CdatPorTipoMovimientoPdfService pdf;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private void validar() {
        Usuario u=new Usuario(); u.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(u,"CDAT_INFORMES_VIEW");
    }
    @GetMapping("/agencias")
    public List<Map<String,Object>> agencias() { validar(); return service.agencias(); }
    @GetMapping("/tipos")
    public List<Map<String,Object>> tipos() { validar(); return service.tipos(); }
    @PostMapping("/consultar")
    public CdatPorTipoMovimientoResponseDTO consultar(@RequestBody CdatPorTipoMovimientoRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r);
        registrar(resultado,"CONSULTAR POR TIPO DE MOVIMIENTO CDAT",http); return resultado;
    }
    @PostMapping("/pdf")
    public ResponseEntity<byte[]> pdf(@RequestBody CdatPorTipoMovimientoRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r); byte[] bytes=pdf.generar(resultado);
        registrar(resultado,"GENERAR PDF POR TIPO DE MOVIMIENTO CDAT",http);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header("Content-Disposition","attachment; filename=por_tipo_movimiento_cdat.pdf").body(bytes);
    }
    private void registrar(CdatPorTipoMovimientoResponseDTO r,String accion,HttpServletRequest http) {
        var s=r.solicitud();
        String agencia=s.idAgencia()==null?"TODAS AUTORIZADAS":service.agencias().stream().filter(a->s.idAgencia().equals(((Number)a.get("id_agencia")).intValue())).map(a->a.get("codigo_agencia").toString()).findFirst().orElse("AUTORIZADA");
        String d="Tipo movimiento="+s.tipoMovimiento()+" | Movimientos="+r.actual().size()+" | Agencia="+agencia+" | Desde="+s.desde()+" | Hasta="+s.hasta()+" | CDAT="+r.actual().stream().map(x->x.get("id_cuenta_cdat")).distinct().count();
        for(String k:List.of("debitos","creditos","neto")) d+=" | "+k+"="+r.actual().stream().map(x->new BigDecimal(x.get(k).toString())).reduce(BigDecimal.ZERO,BigDecimal::add);
        logEventoService.registrarEvento(sesion.idUsuario(),"CDAT",accion,d,http);
    }
}
