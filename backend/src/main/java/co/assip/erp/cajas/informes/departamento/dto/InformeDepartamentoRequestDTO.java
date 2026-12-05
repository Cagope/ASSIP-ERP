package co.assip.erp.cajas.informes.departamento.dto;

import java.time.LocalDate;

public record InformeDepartamentoRequestDTO(
    Integer idAgencia,
    LocalDate fecha,
    Long idCaja,
    String departamento
) {}
