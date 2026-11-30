package co.assip.erp.depositos.informes.saldos;

import co.assip.erp.depositos.informes.saldos.dto.SaldosCorteItemDTO;
import co.assip.erp.depositos.informes.saldos.dto.SaldosCorteResumenDTO;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class SaldosCorteService {

    private final SaldosCorteRepository repository;

    public SaldosCorteService(
            SaldosCorteRepository repository
    ) {
        this.repository = repository;
    }

    public List<SaldosCorteItemDTO> consultar(
            String fechaCorte,
            String agencia,
            String codigoForma,
            List<Integer> agencias
    ) {
        return repository.consultar(
                fechaCorte,
                agencia, codigoForma, agencias
        );
    }

    public SaldosCorteResumenDTO resumen(
            List<SaldosCorteItemDTO> lista
    ) {

        SaldosCorteResumenDTO r =
                new SaldosCorteResumenDTO();

        double totalDebitos =
                lista.stream()
                        .mapToDouble(x -> x.getTotalDebitos() == null ? 0 : x.getTotalDebitos())
                        .sum();

        double totalCreditos =
                lista.stream()
                        .mapToDouble(x -> x.getTotalCreditos() == null ? 0 : x.getTotalCreditos())
                        .sum();

        double totalSaldos =
                lista.stream()
                        .mapToDouble(x -> x.getSaldoCorte() == null ? 0 : x.getSaldoCorte())
                        .sum();

        r.setTotalCuentas(lista.size());
        r.setTotalDebitos(totalDebitos);
        r.setTotalCreditos(totalCreditos);
        r.setTotalSaldos(totalSaldos);

        r.setSaldoPromedio(
                lista.isEmpty()
                        ? 0
                        : totalSaldos / lista.size()
        );

        return r;
    }

    public List<Map<String, Object>> resumenPorAgencia(List<SaldosCorteItemDTO> datos) {
        Map<List<String>, List<SaldosCorteItemDTO>> grupos = new java.util.LinkedHashMap<>();
        for (SaldosCorteItemDTO item : datos) {
            var clave = java.util.Arrays.asList(item.getCodigoAgencia(), item.getCodigoForma());
            grupos.computeIfAbsent(clave, k -> new java.util.ArrayList<>()).add(item);
        }
        List<Map<String, Object>> resultado = new java.util.ArrayList<>();
        for (var grupo : grupos.values()) {
            var primero = grupo.get(0);
            var r = resumen(grupo);
            var estadisticas = grupo.stream().mapToDouble(SaldosCorteItemDTO::getSaldoCorte).summaryStatistics();
            Map<String, Object> fila = new java.util.LinkedHashMap<>();
            fila.put("codigoAgencia", primero.getCodigoAgencia());
            fila.put("nombreAgencia", primero.getAgencia());
            fila.put("codigoForma", primero.getCodigoForma());
            fila.put("nombreForma", primero.getForma());
            fila.put("cantidad", grupo.size());
            fila.put("totalDebitos", r.getTotalDebitos());
            fila.put("totalCreditos", r.getTotalCreditos());
            fila.put("saldo", r.getTotalSaldos());
            fila.put("saldoPromedio", estadisticas.getAverage());
            fila.put("saldoMinimo", estadisticas.getMin());
            fila.put("saldoMaximo", estadisticas.getMax());
            resultado.add(fila);
        }
        return resultado;
    }
}
