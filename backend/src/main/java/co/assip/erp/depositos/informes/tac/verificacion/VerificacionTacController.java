package co.assip.erp.depositos.informes.tac.verificacion;
import co.assip.erp.depositos.informes.tac.verificacion.dto.*;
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
@RequestMapping("/depositos/informes/tac/verificacion")
@RequiredArgsConstructor
public class VerificacionTacController {
    private final VerificacionTacService service;
    private final VerificacionTacExcelService excel;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;
    private void validar() {
        Usuario u=new Usuario();
        u.setIdUsuario(sesion.idUsuario());
        acceso.validarAcceso(u,"DEPOSITOS_TAC_VERIFICACION");
    }
    @GetMapping("/agencias") public List<VerificacionTacAgenciaDTO> agencias(){validar();return service.agencias();}
    @PostMapping public VerificacionTacResponseDTO consultar(@RequestBody VerificacionTacRequestDTO q,HttpServletRequest h){
        validar();var r=service.consultar(q);auditar("CONSULTAR LISTADO DE VERIFICACION TAC",q,r,h,"");return r;
    }
    @PostMapping("/excel") public ResponseEntity<byte[]> exportar(@RequestBody VerificacionTacRequestDTO q,HttpServletRequest h){
        validar();var r=service.consultar(q);byte[] bytes=excel.generar(r);
        String nombre="verificacion_tac_"+r.fechaCorte()+".xlsx";
        auditar("EXPORTAR LISTADO DE VERIFICACION TAC",q,r,h," | Formato=EXCEL | Archivo="+nombre);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(nombre).build().toString()).body(bytes);
    }
    private void auditar(String accion,VerificacionTacRequestDTO q,VerificacionTacResponseDTO r,HttpServletRequest h,String extra){
        String agencias=r.agencias().stream().map(a->a.codigo()+" - "+a.nombre()).collect(java.util.stream.Collectors.joining("; "));
        log.registrarEvento(sesion.idUsuario(),"DEPOSITOS",accion,(q.agencia()==0?"Alcance=TODAS | Agencias=":"Agencia=")+agencias+" | Fecha de corte="+r.fechaCorte()+" | Cuentas="+r.resumen().totalCuentas()+" | Saldo total="+r.resumen().saldoTotal()+extra,h);
    }
}
