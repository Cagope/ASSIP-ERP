package co.assip.erp.cartera.gestion_cobro.prejuridico.dto;

import java.time.LocalDate;
import java.util.List;

public record PrejuridicoSolicitudDTO(
        Integer idAgencia,
        String actuacion,
        LocalDate corte,
        LocalDate plazo,
        Integer idAbogado,
        List<PrejuridicoSeleccionDTO> seleccion) {
}
