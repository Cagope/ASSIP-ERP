package co.assip.erp.nomina.informes.planta_personal.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PlantaPersonalFilaDTO(
        Integer idEmpleado, String agencia, String documento, String nombre,
        String cargo, String seccion, String tipoContrato, LocalDate fechaInicio,
        LocalDate fechaFin, Long antiguedadMeses, BigDecimal salarioBase,
        String periodoPago, String estado) {
}
