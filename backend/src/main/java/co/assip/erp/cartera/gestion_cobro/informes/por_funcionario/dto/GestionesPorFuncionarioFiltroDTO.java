package co.assip.erp.cartera.gestion_cobro.informes.por_funcionario.dto;

import java.time.LocalDate;

public record GestionesPorFuncionarioFiltroDTO(
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate desde,
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate hasta, Integer idAgencia,
        String tipoGestion, String tipoDeudor,
        Integer idFuncionario) {
}
