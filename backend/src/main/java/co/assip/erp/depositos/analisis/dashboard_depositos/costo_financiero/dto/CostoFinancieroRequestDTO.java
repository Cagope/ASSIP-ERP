package co.assip.erp.depositos.analisis.dashboard_depositos.costo_financiero.dto;

import java.time.LocalDate;

public record CostoFinancieroRequestDTO(Integer idAgencia, LocalDate fechaCorte,
                                    Integer meses, String codigoForma) {}
