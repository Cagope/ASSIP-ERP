package co.assip.erp.cajas.informes.movimientos_recaudos_convenios.dto;

import java.time.LocalDate;
import lombok.Data;

@Data
public class MovimientosRecaudosConveniosRequestDTO {
    private Integer idAgencia;
    private LocalDate fechaDesde;
    private LocalDate fechaHasta;
    private Long idConvenio;
}
