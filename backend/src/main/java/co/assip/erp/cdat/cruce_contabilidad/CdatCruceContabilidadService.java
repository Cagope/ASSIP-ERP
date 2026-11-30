package co.assip.erp.cdat.cruce_contabilidad;

import co.assip.erp.cdat.cruce_contabilidad.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;

@Service
@RequiredArgsConstructor
public class CdatCruceContabilidadService {
    private final CdatCruceContabilidadRepository repository;

    private List<Integer> ids(Integer agencia) {
        var ids = SecurityUtils.getAgencias();
        if (ids.isEmpty() || (agencia != null && !ids.contains(agencia))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        return agencia == null ? ids : List.of(agencia);
    }

    public List<Map<String,Object>> agencias() {
        return repository.agencias(ids(null));
    }

    @Transactional(readOnly = true)
    public CdatCruceContabilidadResponseDTO consultar(CdatCruceContabilidadRequestDTO r) {
        if (r.fechaCorte() == null || r.fechaCorte().isAfter(LocalDate.now(ZoneId.of("America/Bogota")))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fecha de corte inválida");
        }
        var detalle = repository.consultar(ids(r.idAgencia()), r.fechaCorte());
        Map<String,Object> resumen = new LinkedHashMap<>();
        for (String campo : List.of("saldo_cdat", "saldo_contabilidad", "diferencia")) {
            BigDecimal total = BigDecimal.ZERO;
            boolean completo = !detalle.isEmpty();
            for (var fila : detalle) {
                Object valor = fila.get(campo);
                if (valor == null) { completo = false; break; }
                total = total.add(new BigDecimal(valor.toString()));
            }
            resumen.put(campo, completo ? total : null);
        }
        resumen.put("completo", resumen.get("diferencia") != null);
        return new CdatCruceContabilidadResponseDTO(r, detalle, resumen);
    }
}
