package co.assip.erp.depositos.analisis.dashboard_depositos.estabilidad.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EstabilidadResponseDTO(
        String agencia, LocalDate fechaInicial, LocalDate fechaFinal,
        String codigoForma, List<Serie> grupos, List<Serie> formas) {

    public record Punto(LocalDate fecha, BigDecimal saldo, BigDecimal entradas,
                        BigDecimal salidas, long movimientos) {}

    public record Mes(LocalDate fecha, BigDecimal inicial, BigDecimal saldo,
                      BigDecimal entradas, BigDecimal salidas, BigDecimal variacion,
                      BigDecimal variacionPorcentaje, long movimientos) {}

    public record Serie(String codigo, String nombre, int dias,
                        BigDecimal saldoInicial, BigDecimal saldoFinal,
                        BigDecimal promedio, BigDecimal minimo, BigDecimal maximo,
                        BigDecimal desviacion, BigDecimal volatilidad,
                        BigDecimal estabilidad, BigDecimal variacion,
                        BigDecimal crecimiento, BigDecimal entradas, BigDecimal salidas,
                        BigDecimal mayorCaidaMensual, long mesesDisminucion,
                        List<Mes> mensual, List<Punto> diario) {}
}
