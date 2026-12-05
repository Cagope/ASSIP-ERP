package co.assip.erp.cdat.informes.intereses_retencion;

import co.assip.erp.cdat.informes.intereses_retencion.dto.*;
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
@RequestMapping("/cdat/informes/intereses-retencion")
@RequiredArgsConstructor
public class CdatInteresesRetencionController {
    private final CdatInteresesRetencionService service;
    private final CdatInteresesRetencionPdfService pdf;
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
    public CdatInteresesRetencionResponseDTO consultar(@RequestBody CdatInteresesRetencionRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r);
        registrar(resultado,"CONSULTAR INTERESES Y RETENCION CDAT",http); return resultado;
    }
    @PostMapping("/pdf")
    public ResponseEntity<byte[]> pdf(@RequestBody CdatInteresesRetencionRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r); byte[] bytes=pdf.generar(resultado);
        registrar(resultado,"GENERAR PDF INTERESES Y RETENCION CDAT",http);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header("Content-Disposition","attachment; filename=intereses_retencion_cdat.pdf").body(bytes);
    }
    @PostMapping("/auditar-excel")
    public ResponseEntity<Void> auditarExcel(
            @RequestBody CdatInteresesRetencionRequestDTO solicitud,
            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(solicitud);
        registrar(resultado, "EXPORTAR EXCEL INTERESES Y RETENCION CDAT", http);
        return ResponseEntity.noContent().build();
    }

    private void registrar(CdatInteresesRetencionResponseDTO r,String accion,HttpServletRequest http) {
        var s=r.solicitud();
        String agencia=s.idAgencia()==null?"TODAS AUTORIZADAS":service.agencias().stream().filter(a->s.idAgencia().equals(((Number)a.get("id_agencia")).intValue())).map(a->a.get("codigo_agencia").toString()).findFirst().orElse("AUTORIZADA");
        String d="Agencia="+agencia+" | Desde="+s.desde()+" | Hasta="+s.hasta()+" | Comparativo="+s.comparar()+" | CDAT="+r.actual().stream().map(x->x.get("id_cuenta_cdat")).distinct().count();
        for(String k:List.of("causado","pagado","retencion","reversion","neta")) d+=" | "+k+"="+r.actual().stream().map(x->new BigDecimal(x.get(k).toString())).reduce(BigDecimal.ZERO,BigDecimal::add);
        logEventoService.registrarEvento(sesion.idUsuario(),"CDAT",accion,d,http);
    }
}
