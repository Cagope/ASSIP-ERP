package co.assip.erp.cdat.informes.datos_basicos;

import co.assip.erp.cdat.informes.datos_basicos.dto.*;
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
@RequestMapping("/cdat/informes/datos-basicos")
@RequiredArgsConstructor
public class CdatDatosBasicosController {
    private final CdatDatosBasicosService service;
    private final CdatDatosBasicosPdfService pdf;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private void validar() {
        Usuario u=new Usuario(); u.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(u,"CDAT_INFORMES_VIEW");
    }
    @GetMapping("/agencias")
    public List<Map<String,Object>> agencias() { validar(); return service.agencias(); }
    @GetMapping("/periodos")
    public List<Map<String,Object>> periodos(@RequestParam(required=false) Integer idAgencia) { validar(); return service.periodos(idAgencia); }
    @PostMapping("/consultar")
    public CdatDatosBasicosResponseDTO consultar(@RequestBody CdatDatosBasicosRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r);
        registrar(resultado,"CONSULTAR DATOS BASICOS CDAT",http); return resultado;
    }
    @PostMapping("/pdf")
    public ResponseEntity<byte[]> pdf(@RequestBody CdatDatosBasicosRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r); byte[] bytes=pdf.generar(resultado);
        registrar(resultado,"GENERAR PDF DATOS BASICOS CDAT",http);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header("Content-Disposition","attachment; filename=datos_basicos_cdat.pdf").body(bytes);
    }
    // Registra la exportación solicitada con los filtros validados en el servidor.
    @PostMapping("/auditoria-excel")
    public ResponseEntity<Void> auditoriaExcel(
            @RequestBody CdatDatosBasicosRequestDTO solicitud,
            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(solicitud);
        registrar(resultado, "EXPORTAR EXCEL DATOS BASICOS CDAT", http);
        return ResponseEntity.noContent().build();
    }

    private void registrar(CdatDatosBasicosResponseDTO r,String accion,HttpServletRequest http) {
        var s=r.solicitud();
        String agencia=s.idAgencia()==null?"TODAS AUTORIZADAS":service.agencias().stream().filter(a->s.idAgencia().equals(((Number)a.get("id_agencia")).intValue())).map(a->a.get("codigo_agencia").toString()).findFirst().orElse("AUTORIZADA");
        String d="Fuente="+s.fuente()+" | Periodo="+s.anio()+"-"+s.mes()+" | Agencia="+agencia+" | Estado="+s.estado()+" | CDAT="+r.detalle().size();
        d += " | Activos=" + r.detalle().stream().filter(x -> "A".equals(x.get("estado_cdat"))).count();
        d += " | Cancelados=" + r.detalle().stream().filter(x -> "C".equals(x.get("estado_cdat"))).count();
        for(String k:List.of("valor_apertura_cdat","saldo_actual_cdat")) {
            d+=" | "+k+"="+r.detalle().stream().map(x->x.get(k)==null?BigDecimal.ZERO:new BigDecimal(x.get(k).toString())).reduce(BigDecimal.ZERO,BigDecimal::add);
        }
        logEventoService.registrarEvento(sesion.idUsuario(),"CDAT",accion,d,http);
    }
}
