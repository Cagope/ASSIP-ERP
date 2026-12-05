package co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos.dto;

import java.time.LocalDate;

public record CdatVencimientosRequestDTO(Integer idAgencia, LocalDate fechaCorte, Integer horizonteDias) {}
