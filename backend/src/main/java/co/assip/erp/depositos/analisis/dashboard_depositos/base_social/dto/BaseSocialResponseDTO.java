package co.assip.erp.depositos.analisis.dashboard_depositos.base_social.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record BaseSocialResponseDTO(
        LocalDate fechaInicial, LocalDate fechaFinal,
        String modalidad, String agencia,
        Punto inicial, Punto cierre,
        long ingresos, long reingresos, long salidas,
        long crecimientoNeto, BigDecimal variacionAportes,
        BigDecimal crecimientoPorcentual, List<Punto> evolucion
) {
    public record Punto(LocalDate fecha, long asociados, BigDecimal saldoAportes,
                        BigDecimal aportePromedio, long ingresos,
                        long reingresos, long salidas) {}
}
