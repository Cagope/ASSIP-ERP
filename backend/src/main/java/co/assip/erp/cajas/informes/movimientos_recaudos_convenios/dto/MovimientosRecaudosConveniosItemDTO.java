package co.assip.erp.cajas.informes.movimientos_recaudos_convenios.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MovimientosRecaudosConveniosItemDTO {
    private Long idRecaudoConvenio;
    private LocalDate fechaRecaudo;
    private String codigoConvenio;
    private String nombreConvenio;
    private String codigoCuenta;
    private String numeroFactura;
    private String tipoComprobante;
    private String numeroComprobante;
    private String estadoRecaudo;
    private BigDecimal valorRecaudo;
}
