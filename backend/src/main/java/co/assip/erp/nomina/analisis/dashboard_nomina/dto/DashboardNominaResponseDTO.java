package co.assip.erp.nomina.analisis.dashboard_nomina.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardNominaResponseDTO(
        long empleadosActivos,
        long empleadosInactivos,
        long contratosActivos,
        long empleadosSinContrato,
        long cantidadAgencias,
        BigDecimal salariosMensuales,
        BigDecimal salarioPromedio,
        List<Grupo> porAgencia,
        List<Grupo> porSeccion,
        List<Grupo> porTipoContrato,
        List<Grupo> porAgenciaSeccion
) {
    public record Grupo(String codigoAgencia, String nombre,
            long empleados, long contratos, BigDecimal salarios) {}
}
