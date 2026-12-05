package co.assip.erp.depositos.informes.estadisticos_asociados;

import co.assip.erp.depositos.informes.estadisticos_asociados.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EstadisticosAsociadosService {

    private final EstadisticosAsociadosRepository repository;

    public EstadisticosAsociadosResponseDTO consultar(
            EstadisticosAsociadosRequestDTO request
    ) {

        validar(request);

        // Una sola población para el resumen, los bloques y el detalle.
        List<EstadisticosAsociadosRow> rows = repository.consultarRows(request);
        List<EstadisticosAsociadosItemDTO> items = repository.consultar(rows);
        List<EstadisticosAsociadosDetalleDTO> detalle = repository.consultarDetalle(rows);

        Integer totalAsociados = rows.size();
        BigDecimal totalAportes = rows.stream()
                .map(EstadisticosAsociadosRow::getSaldoAportes)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Cada bloque puede excluir personas sin categoría informada.
        Map<String, Integer> totalesPorGrupo = items.stream()
                .collect(Collectors.groupingBy(
                        EstadisticosAsociadosItemDTO::getGrupo,
                        Collectors.summingInt(EstadisticosAsociadosItemDTO::getCantidad)
                ));

        List<EstadisticosAsociadosItemDTO> itemsFinal =
                items.stream()
                        .map(item ->
                                EstadisticosAsociadosItemDTO.builder()
                                        .grupo(item.getGrupo())
                                        .categoria(item.getCategoria())
                                        .cantidad(item.getCantidad())
                                        .saldoTotal(item.getSaldoTotal())
                                        .porcentaje(
                                                totalesPorGrupo.get(item.getGrupo()) == 0
                                                        ? BigDecimal.ZERO
                                                        : BigDecimal.valueOf(item.getCantidad())
                                                        .multiply(BigDecimal.valueOf(100))
                                                        .divide(
                                                                BigDecimal.valueOf(totalesPorGrupo.get(item.getGrupo())),
                                                                2,
                                                                RoundingMode.HALF_UP
                                                        )
                                        )
                                        .build()
                        )
                        .toList();

        EstadisticosAsociadosResumenDTO resumen =
                EstadisticosAsociadosResumenDTO.builder()
                        .totalAsociados(totalAsociados)
                        .totalAportes(totalAportes)
                        .build();

        return EstadisticosAsociadosResponseDTO.builder()
                .resumen(resumen)
                .items(itemsFinal)
                .detalle(detalle)
                .build();

    }

    private void validar(
            EstadisticosAsociadosRequestDTO request
    ) {

        if (request.getFechaCorte() == null) {
            throw new RuntimeException("La fecha de corte es obligatoria.");
        }

        if (request.getIdAgencia() == null) {
            throw new RuntimeException("Debe seleccionar una agencia.");
        }

        if (request.getCodigoForma() == null
                || request.getCodigoForma().isBlank()) {
            throw new RuntimeException("Debe seleccionar una forma de ahorro.");
        }

    }

}