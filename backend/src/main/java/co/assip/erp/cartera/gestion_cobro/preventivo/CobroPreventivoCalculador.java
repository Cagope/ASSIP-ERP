package co.assip.erp.cartera.gestion_cobro.preventivo;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Proyección informativa de una cuota a su fecha de capital.
 * Duplicación temporal de PagoCuotasV1Service (backup 2026-12-03).
 * No liquida mora ni otros conceptos, ni ejecuta operaciones financieras.
 */
@Component
public class CobroPreventivoCalculador {

    private static final MathContext MC = MathContext.DECIMAL128;
    private static final BigDecimal DIVISOR = new BigDecimal("36000");

    public Resultado calcular(Map<String, Object> fila) {
        BigDecimal saldo = dinero(fila, "saldo_actual");
        BigDecimal tasa = dinero(fila, "tasa_nominal_anual");
        int meses = entero(fila, "periodo_meses");
        int amortizacion = entero(fila, "amortizacion_capital");
        int plazo = entero(fila, "plazo");
        int pagadas = fila.get("altura_cuota") == null
                ? 0 : entero(fila, "altura_cuota");
        if (meses <= 0 || amortizacion <= 0 || plazo <= 0
                || plazo % amortizacion != 0 || pagadas < 0
                || pagadas >= plazo / amortizacion) {
            throw new IllegalArgumentException("Periodicidad o altura de cuota inválida.");
        }
        LocalDate vencimiento = fecha(fila, "fecha_vencimiento");
        LocalDate fin = fecha(fila, "fecha_final");
        String tipo = String.valueOf(fila.get("codigo_tipo_cuota"));
        BigDecimal capital;
        BigDecimal intereses;

        // Cuota fija: mismo factor y redondeo bancario del recaudo.
        if ("1".equals(tipo)) {
            BigDecimal cuota = dinero(fila, "valor_cuota_maestro");
            BigDecimal factor = tasa.multiply(BigDecimal.valueOf(meses), MC)
                    .divide(new BigDecimal("1200"), MC);
            intereses = saldo.multiply(factor, MC).setScale(0, RoundingMode.HALF_EVEN);
            capital = cuota.subtract(intereses).setScale(0, RoundingMode.HALF_EVEN);
            if (capital.signum() < 0) {
                throw new IllegalArgumentException("Cuota fija inferior a sus intereses.");
            }
        } else if ("2".equals(tipo)) {
            // Cuota variable: capital contractual y saldo inicial para intereses.
            capital = dinero(fila, pagadas == 0
                    ? "valor_primera_cuota" : "valor_cuota_maestro");
            String modalidad = String.valueOf(fila.get("tipo_modalidad_interes"));
            int dias;
            if ("A".equalsIgnoreCase(modalidad)) {
                LocalDate hasta = fecha(fila, "intereses_pagados_hasta");
                int periodo = Math.multiplyExact(meses, 30);
                if (!vencimiento.isBefore(fin)) {
                    dias = Math.max(0, dias360(hasta, vencimiento));
                } else if (vencimiento.isAfter(hasta)) {
                    dias = Math.multiplyExact(Math.max(1,
                            Math.floorDiv(dias360(hasta, vencimiento), periodo)), periodo);
                } else {
                    dias = periodo;
                }
            } else if ("V".equalsIgnoreCase(modalidad)) {
                dias = dias360(fecha(fila, "ultima_fecha_interes"), vencimiento);
                if (dias < 0) {
                    throw new IllegalArgumentException("Vencimiento anterior al último interés.");
                }
            } else {
                throw new IllegalArgumentException("Modalidad de intereses no reconocida.");
            }
            intereses = saldo.multiply(tasa, MC)
                    .multiply(BigDecimal.valueOf(dias), MC)
                    .divide(DIVISOR, MC).setScale(0, RoundingMode.HALF_UP);
        } else {
            throw new IllegalArgumentException("Tipo de cuota no reconocido.");
        }
        capital = !vencimiento.isBefore(fin) ? saldo : capital.min(saldo);
        return new Resultado(capital, intereses);
    }

    private static int dias360(LocalDate desde, LocalDate hasta) {
        return Math.toIntExact((hasta.getYear() - desde.getYear()) * 360L
                + (hasta.getMonthValue() - desde.getMonthValue()) * 30L
                + Math.min(hasta.getDayOfMonth(), 30)
                - Math.min(desde.getDayOfMonth(), 30));
    }

    private static BigDecimal dinero(Map<String, Object> fila, String campo) {
        Object valor = fila.get(campo);
        if (valor == null) {
            throw new IllegalArgumentException("Falta " + campo);
        }
        BigDecimal numero = new BigDecimal(valor.toString());
        if (numero.signum() < 0) {
            throw new IllegalArgumentException("Valor negativo: " + campo);
        }
        return numero;
    }

    private static int entero(Map<String, Object> fila, String campo) {
        return dinero(fila, campo).intValueExact();
    }

    private static LocalDate fecha(Map<String, Object> fila, String campo) {
        Object valor = fila.get(campo);
        if (valor instanceof LocalDate local) return local;
        if (valor instanceof java.sql.Date sql) return sql.toLocalDate();
        throw new IllegalArgumentException("Fecha ausente o inválida: " + campo);
    }

    public record Resultado(BigDecimal capital, BigDecimal intereses) {}
}
