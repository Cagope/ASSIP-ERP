package co.assip.erp.cdat.informes.movimientos_por_valor;

import co.assip.erp.cdat.informes.movimientos_por_valor.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CdatMovimientosPorValorService {
    private final CdatMovimientosPorValorRepository repository;
    private List<Integer> ids(Integer agencia) {
        var ids = SecurityUtils.getAgencias();
        if (ids.isEmpty() || (agencia != null && !ids.contains(agencia)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Agencia no autorizada");
        return agencia == null ? ids : List.of(agencia);
    }
    public List<Map<String,Object>> agencias() { return repository.agencias(ids(null)); }
    @Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public CdatMovimientosPorValorResponseDTO consultar(CdatMovimientosPorValorRequestDTO r) {
        if (r.desde()==null || r.hasta()==null || r.hasta().isBefore(r.desde()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Rango de fechas inválido");
        var ids=ids(r.idAgencia());
        if (r.valor()==null || r.valor().signum() <= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Ingrese un valor mayor que cero");
        return new CdatMovimientosPorValorResponseDTO(r,repository.movimientos(r.desde(),r.hasta(),ids,r.valor()),
            List.of());
    }
}
