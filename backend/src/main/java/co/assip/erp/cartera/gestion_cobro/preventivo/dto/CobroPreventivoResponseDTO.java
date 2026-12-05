package co.assip.erp.cartera.gestion_cobro.preventivo.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record CobroPreventivoResponseDTO(
        LocalDate desde,
        LocalDate hasta,
        List<Map<String, Object>> detalle) {
}
