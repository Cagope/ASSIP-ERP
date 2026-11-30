package co.assip.erp.cajas.informes.movimientos_recaudos_convenios.dto;

import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MovimientosRecaudosConveniosResultadoDTO {
    private Integer cantidadRecaudos;
    private Integer cantidadProcesados;
    private Integer cantidadRecibidos;
    private BigDecimal valorTotal;
    private BigDecimal valorProcesado;
    private BigDecimal valorRecibido;
    private List<MovimientosRecaudosConveniosItemDTO> items;
}
