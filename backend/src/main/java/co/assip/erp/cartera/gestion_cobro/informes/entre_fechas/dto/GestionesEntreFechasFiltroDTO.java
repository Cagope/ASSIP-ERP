package co.assip.erp.cartera.gestion_cobro.informes.entre_fechas.dto;

import java.time.LocalDate;

public record GestionesEntreFechasFiltroDTO(
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate desde,
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate hasta, Integer idAgencia,
        String tipoGestion, String tipoDeudor,
        Integer idFuncionario, Integer idAbogado) {
}
