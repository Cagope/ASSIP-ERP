package co.assip.erp.tesoreria.informes.concentracionbancaria.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class ConcentracionBancariaRequestDTO {
    private Integer idAgencia;
    private LocalDate fechaCorte;
    private String grupo;
    private String modalidad;
}
