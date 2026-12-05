package co.assip.erp.tesoreria.informes.disponibilidad.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class DisponibilidadRecursosRequestDTO {
    private Integer idAgencia;
    private LocalDate fechaCorte;
    private String grupo;
    private String modalidad;
}
