package co.assip.erp.cartera.gestion_cobro.llamadas.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Resultado de la consulta general o individual de llamadas. */
public record LlamadasResponseDTO(
        LocalDate corte,
        List<Map<String, Object>> detalle) {
}
