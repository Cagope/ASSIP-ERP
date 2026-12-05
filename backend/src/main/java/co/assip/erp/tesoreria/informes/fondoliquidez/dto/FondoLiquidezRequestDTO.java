package co.assip.erp.tesoreria.informes.fondoliquidez.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class FondoLiquidezRequestDTO {
    private Integer idAgencia;
    private LocalDate fechaCorte;
    private String grupo;
    private String modalidad;
}
