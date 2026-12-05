package co.assip.erp.cajas.informes.general.dto;

import java.time.LocalDate;

public record InformeGeneralRequestDTO(Integer idAgencia, LocalDate fecha, Long idCaja) {}
