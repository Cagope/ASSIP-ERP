package co.assip.erp.cdat.informes.causacion_mensual_intereses;

import co.assip.erp.cdat.informes.causacion_mensual_intereses.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CdatCausacionMensualInteresesService {
    private final CdatCausacionMensualInteresesRepository repository;
    private List<Integer> ids(Integer agencia) {
        var ids = SecurityUtils.getAgencias();
        if (ids.isEmpty() || (agencia != null && !ids.contains(agencia)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Agencia no autorizada");
        return agencia == null ? ids : List.of(agencia);
    }
    public List<Map<String,Object>> agencias() { return repository.agencias(ids(null)); }
    public List<Map<String,Object>> periodos(Integer agencia) { return repository.periodos(ids(agencia)); }
    @Transactional(readOnly=true)
    public CdatCausacionMensualInteresesResponseDTO consultar(CdatCausacionMensualInteresesRequestDTO r) {
        if (r.anio()==null || r.anio()<1 || r.anio()>9999 || r.mes()==null || r.mes()<1 || r.mes()>12)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Período inválido");
        var agencias = ids(r.idAgencia());
        return new CdatCausacionMensualInteresesResponseDTO(
                r,
                repository.detalle(agencias, r.anio(), r.mes()),
                repository.cobertura(agencias, r.anio(), r.mes())
        );
    }
}
