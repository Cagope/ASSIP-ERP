package co.assip.erp.depositos.informes.tac.novedades_titulos;
import co.assip.erp.depositos.informes.tac.novedades_titulos.dto.*;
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
@RequestMapping("/depositos/informes/tac/novedades-titulos")
@RequiredArgsConstructor
public class NovedadesTitulosTacController {
    private final NovedadesTitulosTacService service;
    private final NovedadesTitulosTacExcelService excel;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;
    private void validar() {
        Usuario u=new Usuario();
        u.setIdUsuario(sesion.idUsuario());
        acceso.validarAcceso(u,"DEPOSITOS_TAC_NOVEDADES_TITULOS");
    }
    @GetMapping("/agencias") public List<NovedadesTitulosTacAgenciaDTO> agencias(){validar();return service.agencias();}
    @PostMapping public NovedadesTitulosTacResponseDTO consultar(@RequestBody NovedadesTitulosTacRequestDTO q,HttpServletRequest h){
        validar();var r=service.consultar(q);auditar("CONSULTAR NOVEDADES DE TITULOS TAC",q,r,h,"");return r;
    }
    @PostMapping("/excel") public ResponseEntity<byte[]> exportar(@RequestBody NovedadesTitulosTacRequestDTO q,HttpServletRequest h){
        validar();var r=service.consultar(q);byte[] bytes=excel.generar(r);
        String nombre="novedades_titulos_tac_"+r.tipo().toLowerCase(Locale.ROOT).replace(" ","_")+"_"+r.fechaInicial()+"_"+r.fechaFinal()+".xlsx";
        auditar("EXPORTAR NOVEDADES DE TITULOS TAC",q,r,h," | Formato=EXCEL | Archivo="+nombre);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(nombre).build().toString()).body(bytes);
    }
    private void auditar(String accion,NovedadesTitulosTacRequestDTO q,NovedadesTitulosTacResponseDTO r,HttpServletRequest h,String extra){
        String agencias=r.agencias().stream().map(a->a.codigo()+" - "+a.nombre()).collect(java.util.stream.Collectors.joining("; "));
        log.registrarEvento(sesion.idUsuario(),"DEPOSITOS",accion,(q.agencia()==0?"Alcance=TODAS | Agencias=":"Agencia=")+agencias+" | Tipo="+r.tipo()+" | Fecha inicial="+r.fechaInicial()+" | Fecha final="+r.fechaFinal()+" | Cuentas="+r.resumen().totalCuentas()+" | Saldo total="+r.resumen().saldoTotal()+extra,h);
    }
}
