package co.assip.erp.cartera.gestion_cobro.informes.seguimiento_cartas.dto;

import java.time.LocalDate;

public record SeguimientoCartasFiltroDTO(
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate desde,
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate hasta, Integer idAgencia,
        String tipoCarta, String tipoDeudor, String estadoCredito,
        Integer idFuncionario) {
}
