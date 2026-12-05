package co.assip.erp.cdat.analisis.dashboard_cdat.general.dto;

import java.time.LocalDate;

public record CdatGeneralRequestDTO(Integer idAgencia, LocalDate fechaCorte, Integer meses) {}
