package co.assip.erp.contabilidad.informes.libro_registro_social;
import co.assip.erp.contabilidad.informes.libro_registro_social.dto.*;
import java.util.*;
import java.time.*;
import java.math.*;
import lombok.RequiredArgsConstructor;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/libro-registro-social")
public class LibroRegistroSocialController {
    private final LibroRegistroSocialService service;
    private final LibroRegistroSocialPdfService pdf;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;
    private void validar() {
        Usuario u=new Usuario(); u.setIdUsuario(sesion.idUsuario());
        acceso.validarAcceso(u,"CONTABILIDAD_LIBRO_REGISTRO_SOCIAL");
    }
    @GetMapping("/agencias") public List<LibroRegistroSocialAgenciaDTO> agencias(){validar();return service.agencias();}
    @GetMapping("/periodos") public List<LibroRegistroSocialPeriodoDTO> periodos(){validar();return service.periodos();}
    @PostMapping("/consultar") public LibroRegistroSocialResponseDTO consultar(@RequestBody LibroRegistroSocialRequestDTO q,HttpServletRequest h){
        validar(); var r=service.consultar(q); auditar(r,"CONSULTAR LIBRO DE REGISTRO SOCIAL","",h); return r;
    }
    @PostMapping(value="/pdf",produces=MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@RequestBody LibroRegistroSocialRequestDTO q,HttpServletRequest h){
        validar(); var r=service.consultar(q); byte[] bytes=pdf.generar(r,q.formato());
        String nombre="libro_registro_social_"+r.codigoAgencia()+"_"+r.ano()+"_"+q.formato().toLowerCase(Locale.ROOT)+".pdf";
        auditar(r,"GENERAR LIBRO DE REGISTRO SOCIAL"," | Formato=PDF | Modalidad="+q.formato()+" | Archivo="+nombre,h);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(nombre).build().toString()).body(bytes);
    }
    private void auditar(LibroRegistroSocialResponseDTO r,String accion,String extra,HttpServletRequest h){
        var s=r.resumen(); log.registrarEvento(sesion.idUsuario(),"CONTABILIDAD",accion,"Agencia="+r.codigoAgencia()+" - "+r.nombreAgencia()+" | Año="+r.ano()+" | Registros="+s.registros()+" | Con saldo="+s.conSaldo()+" | Sin saldo="+s.sinSaldo()+" | Saldo total="+s.saldoTotal().toPlainString()+extra,h);
    }
}
