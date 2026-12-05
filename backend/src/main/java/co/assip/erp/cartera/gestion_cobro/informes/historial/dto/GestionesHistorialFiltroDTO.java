package co.assip.erp.cartera.gestion_cobro.informes.historial.dto;

import java.time.LocalDate;

public record GestionesHistorialFiltroDTO(
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate desde,
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate hasta, Integer idAgencia, String modalidad, String valor,
        String tipoGestion, String tipoDeudor,
        Integer idFuncionario, Integer idAbogado) {
}
