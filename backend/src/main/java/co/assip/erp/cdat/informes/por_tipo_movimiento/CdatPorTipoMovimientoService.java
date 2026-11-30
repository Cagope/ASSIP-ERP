package co.assip.erp.cdat.informes.por_tipo_movimiento;

import co.assip.erp.cdat.informes.por_tipo_movimiento.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CdatPorTipoMovimientoService {
    private final CdatPorTipoMovimientoRepository repository;
    private List<Integer> ids(Integer agencia) {
        var ids = SecurityUtils.getAgencias();
        if (ids.isEmpty() || (agencia != null && !ids.contains(agencia)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Agencia no autorizada");
        return agencia == null ? ids : List.of(agencia);
    }
    public List<Map<String,Object>> agencias() { return repository.agencias(ids(null)); }
    public List<Map<String,Object>> tipos() { return repository.tipos(); }
    @Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public CdatPorTipoMovimientoResponseDTO consultar(CdatPorTipoMovimientoRequestDTO r) {
        if (r.desde()==null || r.hasta()==null || r.hasta().isBefore(r.desde()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Rango de fechas inválido");
        var ids=ids(r.idAgencia());
        if (r.tipoMovimiento()==null || repository.tipos().stream().noneMatch(t -> r.tipoMovimiento().equals(t.get("codigo_movimiento"))))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Seleccione un tipo de movimiento válido");
        return new CdatPorTipoMovimientoResponseDTO(r,repository.movimientos(r.desde(),r.hasta(),ids,r.tipoMovimiento()),
            r.comparar()?repository.movimientos(r.desde().minusYears(1),r.hasta().minusYears(1),ids,r.tipoMovimiento()):List.of());
    }
}
