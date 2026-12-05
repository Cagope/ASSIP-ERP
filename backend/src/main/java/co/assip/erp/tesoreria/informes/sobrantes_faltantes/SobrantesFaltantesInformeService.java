package co.assip.erp.tesoreria.informes.sobrantes_faltantes;

import co.assip.erp.tesoreria.informes.sobrantes_faltantes.dto.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class SobrantesFaltantesInformeService {
    private final SobrantesFaltantesInformeRepository repository;

    public SobrantesFaltantesInformeService(SobrantesFaltantesInformeRepository repository) {
        this.repository = repository;
    }

    public List<Map<String, Object>> agencias(List<Integer> agencias) {
        return repository.agencias(agencias);
    }

    public List<Map<String, Object>> cajas(List<Integer> agencias) {
        return repository.cajas(agencias);
    }

    public List<Integer> seleccion(FiltrosDTO f, List<Integer> autorizadas) {
        int agencia = f.agencia() == null ? 0 : f.agencia();
        if (agencia != 0 && !autorizadas.contains(agencia)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        return agencia == 0 ? autorizadas : List.of(agencia);
    }

    public InformeDTO consultar(FiltrosDTO f, List<Integer> agencias) {
        if (f.fechaInicial() == null || f.fechaFinal() == null
                || f.fechaInicial().isAfter(f.fechaFinal())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fechas no válidas");
        }
        if (f.tipo() != null && !List.of("TODOS", "SOBRANTE_CAJA", "FALTANTE_CAJA").contains(f.tipo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo no válido");
        }
        if (f.caja() != null && f.caja() != 0 && cajas(agencias).stream()
                .noneMatch(c -> ((Number) c.get("idCaja")).longValue() == f.caja())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Caja no autorizada");
        }
        var filas = repository.consultar(f, agencias);
        BigDecimal s = sumar(filas, "sobrante");
        BigDecimal t = sumar(filas, "faltante");
        long cantidad = filas.stream().filter(r -> "SOBRANTE_CAJA".equals(r.get("proceso_origen"))).count();
        return new InformeDTO(filas, cantidad, filas.size() - cantidad, s, t,
                s.subtract(t), s.add(t));
    }

    private BigDecimal sumar(List<Map<String, Object>> filas, String campo) {
        return filas.stream().map(r -> (BigDecimal) r.get(campo))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
