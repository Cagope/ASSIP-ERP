package co.assip.erp.depositos.informes.valores_canje;

import co.assip.erp.depositos.informes.valores_canje.dto.*;
import org.springframework.stereotype.Service;
import java.util.*;
import java.math.BigDecimal;

@Service
public class ValoresCanjeService {
    private final ValoresCanjeRepository repository;

    public ValoresCanjeService(ValoresCanjeRepository repository) {
        this.repository = repository;
    }

    public List<Map<String, Object>> agencias(List<Integer> agencias) {
        return repository.agencias(agencias);
    }

    public List<Map<String, Object>> formas(List<Integer> agencias) {
        return repository.formas(agencias);
    }

    public ValoresCanjeResponseDTO consultar(int agencia, String forma, List<Integer> agencias) {
        var items = repository.consultar(agencia, forma, agencias);
        var resumen = new ValoresCanjeResumenDTO(
            items.stream().map(ValoresCanjeItemDTO::idPersona).distinct().count(),
            items.stream().map(ValoresCanjeItemDTO::idCuenta).distinct().count(),
            items.size(),
            items.stream().map(ValoresCanjeItemDTO::valorCanje).reduce(BigDecimal.ZERO, BigDecimal::add),
            items.stream().map(ValoresCanjeItemDTO::valorLiberado).reduce(BigDecimal.ZERO, BigDecimal::add),
            items.stream().map(ValoresCanjeItemDTO::saldoPendiente).reduce(BigDecimal.ZERO, BigDecimal::add));
        return new ValoresCanjeResponseDTO(items, resumen);
    }
}
