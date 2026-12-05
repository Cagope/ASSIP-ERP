package co.assip.erp.depositos.analisis.dashboard_depositos.costo_financiero.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CostoFinancieroResponseDTO(
        String agencia, LocalDate fechaInicial, LocalDate fechaFinal,
        String codigoForma, Indicador resumen, List<Indicador> mensual,
        List<Indicador> formas, List<Indicador> detalleMensual,
        List<Forma> catalogo, BigDecimal costoUltimoMes,
        BigDecimal variacionCostoPuntos) {

    public record Forma(String codigo, String nombre) {}

    public record Indicador(
            String codigo, String nombre, LocalDate desde, LocalDate hasta,
            int dias, BigDecimal saldoPromedio, BigDecimal intereses,
            BigDecimal retencion, BigDecimal costoAnualizado,
            BigDecimal costoPorMillon, BigDecimal participacionCosto) {}
}
