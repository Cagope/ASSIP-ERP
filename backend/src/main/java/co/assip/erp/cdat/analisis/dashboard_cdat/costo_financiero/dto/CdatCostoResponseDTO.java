package co.assip.erp.cdat.analisis.dashboard_cdat.costo_financiero.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CdatCostoResponseDTO(String agencia, LocalDate fechaCorte,
        List<Periodo> periodos, List<Periodo> agencias) {
    public record Periodo(String agencia, LocalDate fecha, BigDecimal capital,
            BigDecimal capitalPromedio, BigDecimal tasaNominal, BigDecimal intereses,
            BigDecimal costoMensual, BigDecimal costoAnualizado, String fuente) {}
}
