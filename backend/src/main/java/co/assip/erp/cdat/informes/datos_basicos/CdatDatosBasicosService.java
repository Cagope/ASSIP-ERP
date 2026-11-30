package co.assip.erp.cdat.informes.datos_basicos;

import co.assip.erp.cdat.informes.datos_basicos.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CdatDatosBasicosService {
    private final CdatDatosBasicosRepository repository;
    private List<Integer> ids(Integer agencia) {
        var ids = SecurityUtils.getAgencias();
        if (ids.isEmpty() || (agencia != null && !ids.contains(agencia)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Agencia no autorizada");
        return agencia == null ? ids : List.of(agencia);
    }
    public List<Map<String,Object>> agencias() { return repository.agencias(ids(null)); }
    public List<Map<String,Object>> periodos(Integer agencia) {
        return repository.periodos(ids(agencia));
    }

    @Transactional(readOnly = true)
    public CdatDatosBasicosResponseDTO consultar(CdatDatosBasicosRequestDTO r) {
        String estado = r.estado() == null ? "A" : r.estado().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("A", "C", "TODOS").contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado inválido");
        }
        var agencias = ids(r.idAgencia());
        String fuente = r.fuente() == null ? "ACTUAL" : r.fuente().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ACTUAL", "CIERRE").contains(fuente)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fuente inválida");
        }
        boolean cierre = "CIERRE".equals(fuente);
        Integer anio = cierre ? r.anio() : null;
        Integer mes = cierre ? r.mes() : null;
        boolean comparar = Boolean.TRUE.equals(r.comparar());
        if (cierre && (anio == null || anio < 1900 || mes == null || mes < 1 || mes > 12)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Período inválido");
        }
        if (cierre && repository.periodos(agencias).stream().noneMatch(p ->
                ((Number) p.get("anio")).intValue() == anio &&
                ((Number) p.get("mes")).intValue() == mes)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No existe cierre para todas las agencias seleccionadas");
        }
        var solicitud = new CdatDatosBasicosRequestDTO(r.idAgencia(), estado, fuente, anio, mes, comparar);
        var detalle = cierre ? repository.historico(agencias, estado, anio, mes)
                : repository.detalle(agencias, estado);
        var hoy = java.time.LocalDate.now();
        int hasta = cierre ? anio * 100 + mes : hoy.getYear() * 100 + hoy.getMonthValue();
        var historia = repository.historia(agencias, estado, hasta);
        return new CdatDatosBasicosResponseDTO(solicitud, detalle, historia);
    }
}
