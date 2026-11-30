package co.assip.erp.depositos.informes.tac.saldos;
import co.assip.erp.depositos.informes.tac.saldos.dto.*;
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
@RequestMapping("/depositos/informes/tac/saldos")
@RequiredArgsConstructor
public class SaldosTacController {
    private final SaldosTacService service;
    private final SaldosTacExcelService excel;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;
    private void validar() {
        Usuario u=new Usuario();
        u.setIdUsuario(sesion.idUsuario());
        acceso.validarAcceso(u,"DEPOSITOS_TAC_SALDOS");
    }
    @GetMapping("/agencias") public List<SaldosTacAgenciaDTO> agencias(){validar();return service.agencias();}
    @PostMapping public SaldosTacResponseDTO consultar(@RequestBody SaldosTacRequestDTO q,HttpServletRequest h){
        validar();var r=service.consultar(q);auditar("CONSULTAR SALDOS TAC A UNA FECHA",q,r,h,"");return r;
    }
    @PostMapping("/excel") public ResponseEntity<byte[]> exportar(@RequestBody SaldosTacRequestDTO q,HttpServletRequest h){
        validar();var r=service.consultar(q);byte[] bytes=excel.generar(r);
        String nombre="saldos_tac_"+r.fechaCorte()+".xlsx";
        auditar("EXPORTAR SALDOS TAC A UNA FECHA",q,r,h," | Formato=EXCEL | Archivo="+nombre);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(nombre).build().toString()).body(bytes);
    }
    private void auditar(String accion,SaldosTacRequestDTO q,SaldosTacResponseDTO r,HttpServletRequest h,String extra){
        String agencias=r.agencias().stream().map(a->a.codigo()+" - "+a.nombre()).collect(java.util.stream.Collectors.joining("; "));
        log.registrarEvento(sesion.idUsuario(),"DEPOSITOS",accion,(q.agencia()==0?"Alcance=TODAS | Agencias=":"Agencia=")+agencias+" | Fecha de corte="+r.fechaCorte()+" | Cuentas="+r.resumen().totalCuentas()+" | Saldo total="+r.resumen().saldoTotal()+extra,h);
    }
}
