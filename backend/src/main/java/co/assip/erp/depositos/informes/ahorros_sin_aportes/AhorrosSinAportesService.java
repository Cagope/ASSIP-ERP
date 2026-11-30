package co.assip.erp.depositos.informes.ahorros_sin_aportes;

import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import java.util.*;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class AhorrosSinAportesService {
    private final AhorrosSinAportesRepository repository;

    public Map<String,Object> resumen(List<Map<String,Object>> datos) {
        return Map.of("titulares", datos.stream().map(d -> d.get("documento")).distinct().count(),
                "cuentas", datos.size(), "formas", datos.stream().map(d -> d.get("forma")).distinct().count(),
                "ahorros", datos.stream().map(d -> (BigDecimal)d.get("ahorros")).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    public Map<String,Object> consultar(String fecha, List<Integer> ids, String forma) {
        var datos = repository.consultar(fecha,ids,forma);
        var agencias = repository.agencias(ids).stream().map(a -> a.get("codigo")).toList();
        return Map.of("fecha",fecha,"agencias",agencias,"forma",forma,"detalle",datos,"resumen",resumen(datos));
    }
}
