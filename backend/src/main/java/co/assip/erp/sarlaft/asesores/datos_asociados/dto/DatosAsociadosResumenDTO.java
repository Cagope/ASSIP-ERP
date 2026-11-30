package co.assip.erp.sarlaft.asesores.datos_asociados.dto;

import java.time.LocalDate;

public record DatosAsociadosResumenDTO(
        LocalDate fechaCorte,
        Integer idAgencia,
        long totalAsociados,
        long hombres,
        long mujeres,
        long sinClasificar
) {}
