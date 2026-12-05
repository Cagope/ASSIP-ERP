package co.assip.erp.cartera.gestion_cobro.informes.cartera_abogados.dto;

import java.time.LocalDate;

public record CarteraAbogadosFiltroDTO(
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate desde,
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate hasta, Integer idAgencia,
        String estadoCredito, Long idAbogado) {
}
