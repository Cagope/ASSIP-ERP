package co.assip.erp.cartera.gestion_cobro.segundo_aviso.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Resultado de la consulta de segundo aviso. */
public record SegundoAvisoResponseDTO(
        LocalDate corte,
        List<Map<String, Object>> detalle) {
}
