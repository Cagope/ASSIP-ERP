package co.assip.erp.contabilidad.informes.libro_registro_social;
import co.assip.erp.contabilidad.informes.libro_registro_social.dto.*;
import java.util.*;
import java.time.*;
import java.math.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
@Service
@RequiredArgsConstructor
public class LibroRegistroSocialService {
    private final LibroRegistroSocialRepository repo;
    private final UsuarioSesionService sesion;
    public List<LibroRegistroSocialAgenciaDTO> agencias() {
        return repo.agencias().stream().filter(a->sesion.perteneceA(a.id())).toList();
    }
    public List<LibroRegistroSocialPeriodoDTO> periodos() { return repo.periodos(); }
    @Transactional(readOnly=true)
    public LibroRegistroSocialResponseDTO consultar(LibroRegistroSocialRequestDTO q) {
        if(q==null || q.agencia()==null || q.ano()==null || q.ano()<1900 || q.ano()>LocalDate.now().getYear())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Seleccione agencia y año válido");
        var autorizadas=agencias();
        var seleccion=autorizadas.stream().filter(a->q.agencia()==0 || a.id().equals(q.agencia())).toList();
        if(seleccion.isEmpty() || (q.agencia()==0 && autorizadas.size()!=repo.agencias().size()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Agencia o consolidado no autorizado");
        if(periodos().stream().noneMatch(x->x.ano()==q.ano()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Diciembre no cerrado");
        var detalle=repo.consultar(seleccion.stream().map(LibroRegistroSocialAgenciaDTO::id).toList(),LocalDate.of(q.ano(),12,31));
        long con=detalle.stream().filter(d->d.saldo().signum()!=0).count();
        var resumen=new LibroRegistroSocialResumenDTO(detalle.size(),con,detalle.size()-con,detalle.stream().map(LibroRegistroSocialDetalleDTO::saldo).reduce(BigDecimal.ZERO,BigDecimal::add));
        return new LibroRegistroSocialResponseDTO(q.ano(),q.agencia()==0?"00":seleccion.get(0).codigo(),q.agencia()==0?"CONSOLIDADO INSTITUCIONAL":seleccion.get(0).nombre(),detalle,resumen);
    }
}
