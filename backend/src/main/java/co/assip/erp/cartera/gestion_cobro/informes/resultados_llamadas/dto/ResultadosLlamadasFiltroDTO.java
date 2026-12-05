package co.assip.erp.cartera.gestion_cobro.informes.resultados_llamadas.dto;

import java.time.LocalDate;

public record ResultadosLlamadasFiltroDTO(
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate desde,
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate hasta, Integer idAgencia,
        String resultado, String tipoDeudor,
        Integer idFuncionario) {
}
