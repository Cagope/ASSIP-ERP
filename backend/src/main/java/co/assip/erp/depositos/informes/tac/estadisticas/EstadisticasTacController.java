package co.assip.erp.depositos.informes.tac.estadisticas;
import co.assip.erp.depositos.informes.tac.estadisticas.dto.*;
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
@RequestMapping("/depositos/informes/tac/estadisticas")
@RequiredArgsConstructor
public class EstadisticasTacController {
    private final EstadisticasTacService service;
    private final EstadisticasTacExcelService excel;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;
    private void validar() {
        Usuario u=new Usuario();
        u.setIdUsuario(sesion.idUsuario());
        acceso.validarAcceso(u,"DEPOSITOS_TAC_ESTADISTICAS");
    }
    @GetMapping("/agencias") public List<EstadisticasTacAgenciaDTO> agencias(){validar();return service.agencias();}
    @PostMapping public EstadisticasTacResponseDTO consultar(@RequestBody EstadisticasTacRequestDTO q,HttpServletRequest h){
        validar();var r=service.consultar(q);auditar("CONSULTAR ESTADISTICAS TAC",q,r,h,"");return r;
    }
    @PostMapping("/excel") public ResponseEntity<byte[]> exportar(@RequestBody EstadisticasTacRequestDTO q,HttpServletRequest h){
        validar();var r=service.consultar(q);byte[] bytes=excel.generar(r);
        String nombre="estadisticas_tac_"+r.fechaCorte()+".xlsx";
        auditar("EXPORTAR ESTADISTICAS TAC",q,r,h," | Formato=EXCEL | Archivo="+nombre);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(nombre).build().toString()).body(bytes);
    }
    private void auditar(String accion,EstadisticasTacRequestDTO q,EstadisticasTacResponseDTO r,HttpServletRequest h,String extra){
        String agencias=r.agencias().stream().map(a->a.codigo()+" - "+a.nombre()).collect(java.util.stream.Collectors.joining("; "));
        log.registrarEvento(sesion.idUsuario(),"DEPOSITOS",accion,(q.agencia()==0?"Alcance=TODAS | Agencias=":"Agencia=")+agencias+" | Fecha de corte="+r.fechaCorte()+" | Cuentas="+r.resumen().totalCuentas()+" | Saldo total="+r.resumen().saldoTotal()+" | Al día="+r.resumen().alDia()+" | Con cuotas vencidas="+r.resumen().vencidas()+" | Cuotas vencidas="+r.resumen().cuotasVencidas()+" | Valor faltante="+r.resumen().valorFaltante()+extra,h);
    }
}
