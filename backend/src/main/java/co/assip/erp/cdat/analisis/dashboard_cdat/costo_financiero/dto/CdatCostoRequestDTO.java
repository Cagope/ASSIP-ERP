package co.assip.erp.cdat.analisis.dashboard_cdat.costo_financiero.dto;

import java.time.LocalDate;

public record CdatCostoRequestDTO(Integer idAgencia, LocalDate fechaCorte, Integer meses) {}
