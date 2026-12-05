package co.assip.erp.cartera.gestion_cobro.llamadas.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LlamadasRegistroDTO(
        long credito, long persona, long resultado,
        String nombre, String telefono, String observaciones,
        LocalDate proximoContacto, LocalDate fechaCompromiso,
        BigDecimal valorCompromiso) {
}
