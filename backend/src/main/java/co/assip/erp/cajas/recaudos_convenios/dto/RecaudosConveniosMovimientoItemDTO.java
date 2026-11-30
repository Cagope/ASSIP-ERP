package co.assip.erp.cajas.recaudos_convenios.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecaudosConveniosMovimientoItemDTO {

    private Long idRecaudoConvenio;
    private LocalDate fechaRecaudo;
    private String documentoSoporte;
    private String numeroComprobante;
    private String estadoRecaudo;
    private BigDecimal valorRecaudo;
}