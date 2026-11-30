package co.assip.erp.tesoreria.informes.cheques_caja.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ChequesCajaResponseDTO(
    List<ChequesCajaItemDTO> items,
    ChequesCajaResumenDTO resumen
) {}
