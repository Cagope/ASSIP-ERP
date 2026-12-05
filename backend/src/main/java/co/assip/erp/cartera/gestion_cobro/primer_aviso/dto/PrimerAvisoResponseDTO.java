package co.assip.erp.cartera.gestion_cobro.primer_aviso.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Resultado de la consulta de primer aviso. */
public record PrimerAvisoResponseDTO(
        LocalDate corte,
        List<Map<String, Object>> detalle) {
}
