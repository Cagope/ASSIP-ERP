package co.assip.erp.cdat.informes.movimientos_por_valor;

import co.assip.erp.cdat.informes.movimientos_por_valor.dto.*;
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
@RequestMapping("/cdat/informes/movimientos-por-valor")
@RequiredArgsConstructor
public class CdatMovimientosPorValorController {
    private final CdatMovimientosPorValorService service;
    private final CdatMovimientosPorValorPdfService pdf;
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
    public CdatMovimientosPorValorResponseDTO consultar(@RequestBody CdatMovimientosPorValorRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r);
        registrar(resultado,"CONSULTAR MOVIMIENTOS POR VALOR CDAT",http); return resultado;
    }
    @PostMapping("/pdf")
    public ResponseEntity<byte[]> pdf(@RequestBody CdatMovimientosPorValorRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r); byte[] bytes=pdf.generar(resultado);
        registrar(resultado,"GENERAR PDF MOVIMIENTOS POR VALOR CDAT",http);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header("Content-Disposition","attachment; filename=movimientos_por_valor_cdat.pdf").body(bytes);
    }
    private void registrar(CdatMovimientosPorValorResponseDTO r,String accion,HttpServletRequest http) {
        var s=r.solicitud();
        String agencia=s.idAgencia()==null?"TODAS AUTORIZADAS":service.agencias().stream().filter(a->s.idAgencia().equals(((Number)a.get("id_agencia")).intValue())).map(a->a.get("codigo_agencia").toString()).findFirst().orElse("AUTORIZADA");
        String d="Valor buscado="+s.valor()+" | Movimientos="+r.actual().size()+" | Agencia="+agencia+" | Desde="+s.desde()+" | Hasta="+s.hasta()+" | CDAT="+r.actual().stream().map(x->x.get("id_cuenta_cdat")).distinct().count();
        for(String k:List.of("debitos","creditos","neto")) d+=" | "+k+"="+r.actual().stream().map(x->new BigDecimal(x.get(k).toString())).reduce(BigDecimal.ZERO,BigDecimal::add);
        logEventoService.registrarEvento(sesion.idUsuario(),"CDAT",accion,d,http);
    }
}
