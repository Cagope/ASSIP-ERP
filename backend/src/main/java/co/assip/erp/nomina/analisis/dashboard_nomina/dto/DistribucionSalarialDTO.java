package co.assip.erp.nomina.analisis.dashboard_nomina.dto;

import java.math.BigDecimal;
import java.util.List;
import co.assip.erp.nomina.analisis.dashboard_nomina.dto.DashboardNominaResponseDTO.Grupo;

public record DistribucionSalarialDTO(
        long empleados,
        long contratos,
        BigDecimal salariosMensuales,
        BigDecimal salarioPromedio,
        BigDecimal salarioMinimo,
        BigDecimal salarioMaximo,
        BigDecimal smmlv,
        List<Grupo> porAgencia,
        List<Grupo> porSeccion,
        List<Grupo> porCargo,
        List<Grupo> porRango
) {}
