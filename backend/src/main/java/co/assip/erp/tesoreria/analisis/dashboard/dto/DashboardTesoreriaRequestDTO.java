package co.assip.erp.tesoreria.analisis.dashboard.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class DashboardTesoreriaRequestDTO {
    private Integer idAgencia;
    private LocalDate fechaCorte;
    private LocalDate fechaInicial;
}
