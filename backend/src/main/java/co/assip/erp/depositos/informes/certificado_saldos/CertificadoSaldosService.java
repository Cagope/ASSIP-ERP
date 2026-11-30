package co.assip.erp.depositos.informes.certificado_saldos;
import co.assip.erp.depositos.informes.certificado_saldos.dto.*;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CertificadoSaldosService {
    private final CertificadoSaldosRepository repo;
    private final UsuarioSesionService sesion;
    public List<CertificadoSaldosAgenciaDTO> agencias(){ return repo.agencias(); }
    public List<CertificadoSaldosAgenciaDTO> emisoras(){ return agencias().stream().filter(a->sesion.perteneceA(a.id())).toList(); }
    private List<CertificadoSaldosAgenciaDTO> alcance(Integer id){
        var lista=agencias().stream().filter(a->id!=null && (id==0 || id.equals(a.id()))).toList();
        if(lista.isEmpty()) throw error("Seleccione una agencia válida");
        return lista;
    }
    public List<LocalDate> periodos(Integer id){ return repo.periodos(alcance(id).stream().map(CertificadoSaldosAgenciaDTO::id).toList()); }
    public List<CertificadoSaldosAsociadoDTO> buscar(String d,String n,String p,String s){
        if((d+n+p+s).isBlank()) throw error("Ingrese un criterio de búsqueda");
        return repo.buscar(d,n,p,s);
    }
    @Transactional(readOnly=true)
    public CertificadoSaldosResponseDTO consultar(CertificadoSaldosRequestDTO q){
        if(q.documento()==null || q.documento().isBlank() || q.corte()==null || q.expedicion()==null || q.expedicion().isBefore(q.corte())) throw error("Verifique asociado y fechas");
        var agencias=alcance(q.agencia());
        var ids=agencias.stream().map(CertificadoSaldosAgenciaDTO::id).toList();
        var emisora=emisoras().stream().filter(a->a.id().equals(q.agenciaEmisora())).findFirst().orElseThrow(()->error("Agencia emisora no autorizada"));
        if(!repo.periodos(ids).contains(q.corte())) throw error("El período no tiene todos los cierres requeridos");
        var asociado=repo.buscar(q.documento(),"","","").stream().filter(a->a.documento().equals(q.documento())).findFirst().orElseThrow(()->error("Asociado no encontrado"));
        var d=repo.rendimientosDepositos(q.documento(),q.corte(),ids);
        var c=repo.rendimientosCdat(q.documento(),q.corte(),ids);
        boolean completo=c[3].signum()==0;
        return new CertificadoSaldosResponseDTO(asociado,agencias,emisora,q.corte(),q.expedicion(),repo.depositos(q.documento(),q.corte(),ids),repo.cdats(q.documento(),q.corte(),ids),repo.cartera(q.documento(),q.corte(),ids),new CertificadoSaldosRendimientosDTO(d[0],d[1],d[2],c[0],c[1],c[2],repo.interesesCartera(q.documento(),q.corte(),ids)),completo,completo?"":"Cancelaciones CDAT nuevas: rendimientos no certificados; emisión bloqueada hasta completar su fuente.");
    }
    private ResponseStatusException error(String m){return new ResponseStatusException(HttpStatus.BAD_REQUEST,m);}
}
