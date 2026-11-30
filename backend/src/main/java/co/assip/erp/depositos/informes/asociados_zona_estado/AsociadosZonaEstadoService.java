package co.assip.erp.depositos.informes.asociados_zona_estado;

import co.assip.erp.depositos.informes.asociados_zona_estado.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class AsociadosZonaEstadoService {
    private final AsociadosZonaEstadoRepository repository;
    public Map<String,Object> filtros(List<Integer> agencias) { return repository.filtros(agencias); }

    @Transactional(readOnly = true)
    public AsociadosZonaEstadoResponseDTO consultar(AsociadosZonaEstadoRequestDTO f, List<Integer> agencias) {
        if (f.agencia() != null && f.agencia() != 0) {
            if (!agencias.contains(f.agencia())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
            agencias = List.of(f.agencia());
        }
        if (f.estado() == null || f.estado().length() != 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccione estado");
        var catalogo = repository.filtros(agencias);
        var estados = (List<?>) catalogo.get("estados");
        String estado = estados.stream().map(x -> (Map<?,?>) x).filter(x -> f.estado().equals(x.get("id")))
            .map(x -> x.get("nombre").toString()).findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado inválido"));
        var d = repository.consultar(f, agencias);
        var r = new AsociadosZonaEstadoResumenDTO(d.stream().map(AsociadosZonaEstadoDetalleDTO::documento).distinct().count(), d.size(),
            d.stream().map(AsociadosZonaEstadoDetalleDTO::zona).distinct().count(),
            d.stream().map(x -> x.zona() + "|" + x.subzona()).distinct().count(),
            d.stream().map(AsociadosZonaEstadoDetalleDTO::saldo).reduce(BigDecimal.ZERO, BigDecimal::add));
        return new AsociadosZonaEstadoResponseDTO(LocalDate.now().toString(), estado, d, r);
    }
}
