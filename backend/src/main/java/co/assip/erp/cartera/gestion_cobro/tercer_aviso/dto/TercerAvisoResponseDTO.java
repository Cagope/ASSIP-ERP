package co.assip.erp.cartera.gestion_cobro.tercer_aviso.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Resultado de la consulta de tercer aviso. */
public record TercerAvisoResponseDTO(
        LocalDate corte,
        List<Map<String, Object>> detalle) {
}
