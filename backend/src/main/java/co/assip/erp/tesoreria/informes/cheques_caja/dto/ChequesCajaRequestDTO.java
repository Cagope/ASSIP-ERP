package co.assip.erp.tesoreria.informes.cheques_caja.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ChequesCajaRequestDTO(
    Integer agencia,
    Long caja,
    Integer banco,
    String estado
) {}
