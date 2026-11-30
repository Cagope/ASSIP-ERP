package co.assip.erp.tesoreria.informes.cheques_caja;

import co.assip.erp.tesoreria.informes.cheques_caja.dto.*;
import org.springframework.stereotype.Service;
import java.util.*;
import java.math.BigDecimal;

@Service
public class ChequesCajaService {
    private final ChequesCajaRepository repository;
    public ChequesCajaService(ChequesCajaRepository repository) { this.repository = repository; }
    public List<Map<String, Object>> agencias(List<Integer> agencias) { return repository.agencias(agencias); }
    public List<Map<String, Object>> cajas(List<Integer> agencias) { return repository.cajas(agencias); }
    public List<Map<String, Object>> bancos() { return repository.bancos(); }
    public ChequesCajaResponseDTO consultar(int agencia, long caja, int banco, String estado, List<Integer> agencias) {
        var items = repository.consultar(agencia, caja, banco, estado, agencias);
        var recibidos = items.stream().filter(i -> "RECIBIDO".equals(i.estado())).toList();
        var consignados = items.stream().filter(i -> "CONSIGNADO".equals(i.estado())).toList();
        var pendientes = consignados.stream().filter(i -> i.fechaConfirmacion() == null).toList();
        return new ChequesCajaResponseDTO(items, new ChequesCajaResumenDTO(
            recibidos.size(), sumar(recibidos), consignados.size(), sumar(consignados),
            pendientes.size(), sumar(pendientes), items.size(), sumar(items)));
    }
    private BigDecimal sumar(List<ChequesCajaItemDTO> items) {
        return items.stream().map(ChequesCajaItemDTO::valor).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
