package co.assip.erp.consultas.saldos_consolidados_edad;

import co.assip.erp.consultas.saldos_consolidados_edad.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SaldosConsolidadosEdadService {
    private final SaldosConsolidadosEdadRepository repository;

    private List<Integer> ids(Integer agencia) {
        var ids = SecurityUtils.getAgencias().stream().distinct().toList();
        if (ids.isEmpty() || (agencia != null && agencia != 0 && !ids.contains(agencia))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        return agencia == null || agencia == 0 ? ids : List.of(agencia);
    }

    public List<SaldosConsolidadosEdadRepository.Agencia> agencias() {
        return repository.agencias(ids(null));
    }

    @Transactional(readOnly=true, isolation=Isolation.REPEATABLE_READ)
    public SaldosConsolidadosEdadResponseDTO consultar(SaldosConsolidadosEdadRequestDTO request) {
        LocalDate corte;
        try { corte = YearMonth.of(request.anio(),request.mes()).atEndOfMonth(); }
        catch (DateTimeException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Período inválido"); }
        var ids = ids(request.idAgencia());
        if (!repository.cerrado(corte,ids)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Se requieren cierres de Depósitos, CDAT y Cartera para todas las agencias seleccionadas");
        }
        var detalle = repository.consultar(corte,ids);
        var formas = repository.formas(corte, ids);
        Map<String, BigDecimal> saldosPorForma = new LinkedHashMap<>();
        formas.forEach(f -> saldosPorForma.put(f.codigo(), BigDecimal.ZERO));
        detalle.forEach(d -> d.saldosPorForma().forEach((codigo, saldo) ->
            saldosPorForma.merge(codigo, saldo, BigDecimal::add)));
        var resumen = new SaldosConsolidadosEdadResumenDTO((int) detalle.stream().map(SaldosConsolidadosEdadDetalleDTO::documento).distinct().count(),
            detalle.stream().map(SaldosConsolidadosEdadDetalleDTO::aportes).reduce(BigDecimal.ZERO,BigDecimal::add),
            detalle.stream().map(SaldosConsolidadosEdadDetalleDTO::demasAhorros).reduce(BigDecimal.ZERO,BigDecimal::add),
            detalle.stream().map(SaldosConsolidadosEdadDetalleDTO::cdats).reduce(BigDecimal.ZERO,BigDecimal::add),
            detalle.stream().map(SaldosConsolidadosEdadDetalleDTO::cartera).reduce(BigDecimal.ZERO,BigDecimal::add), saldosPorForma);
        String agencias = repository.agencias(ids).stream().map(SaldosConsolidadosEdadRepository.Agencia::codigoAgencia).collect(Collectors.joining(", "));
        return new SaldosConsolidadosEdadResponseDTO(corte,agencias,resumen,detalle,formas);
    }
}
