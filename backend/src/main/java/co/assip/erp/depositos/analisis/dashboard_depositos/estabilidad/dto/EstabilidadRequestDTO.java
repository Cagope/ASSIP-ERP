package co.assip.erp.depositos.analisis.dashboard_depositos.estabilidad.dto;

import java.time.LocalDate;

public record EstabilidadRequestDTO(Integer idAgencia, LocalDate fechaCorte,
                                    Integer meses, String codigoForma) {}
