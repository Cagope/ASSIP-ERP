package co.assip.erp.cartera.gestion_cobro.prejuridico;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PrejuridicoCalculador {
    private static final MathContext MC = MathContext.DECIMAL128;

    // Estimación informativa de capital e interés corriente; no liquida pagos.
    public void completar(Map<String, Object> f, LocalDate corte) {
        try {
            BigDecimal saldo = numero(f, "saldo_actual");
            BigDecimal tasa = numero(f, "tasa_nominal_anual");
            int periodo = numero(f, "periodo_meses").intValueExact();
            int amort = numero(f, "amortizacion_capital").intValueExact();
            int plazo = numero(f, "plazo").intValueExact();
            int pagadas = numero(f, "altura_cuota").intValueExact();
            if (periodo <= 0 || amort <= 0 || plazo <= 0 || plazo % amort != 0
                    || pagadas < 0 || pagadas >= plazo / amort) {
                throw new IllegalArgumentException("Periodicidad o altura inválida.");
            }
            LocalDate proxima = fecha(f, "fecha_vencimiento");
            LocalDate finalCredito = fecha(f, "fecha_final");
            String tipo = String.valueOf(f.get("codigo_tipo_cuota")).trim();
            String modalidad = String.valueOf(f.get("tipo_modalidad_interes")).trim();
            boolean fija = "1".equals(tipo);
            if (!fija && !"2".equals(tipo)) {
                throw new IllegalArgumentException("Tipo de cuota desconocido.");
            }
            BigDecimal capital = BigDecimal.ZERO;
            BigDecimal interes = BigDecimal.ZERO;
            BigDecimal restante = saldo;
            int cantidad = Math.min(plazo / amort - pagadas,
                    Math.max(0, Math.floorDiv(dias(proxima, corte), amort * 30) + 1));
            if (fija) {
                BigDecimal factor = tasa.multiply(BigDecimal.valueOf(periodo), MC)
                        .divide(new BigDecimal("1200"), MC);
                for (int i = 0; i < cantidad && restante.signum() > 0; i++) {
                    BigDecimal ic = restante.multiply(factor, MC).setScale(0, RoundingMode.HALF_EVEN);
                    BigDecimal cc = numero(f, "valor_cuota_maestro").subtract(ic)
                            .setScale(0, RoundingMode.HALF_EVEN).min(restante);
                    if (cc.signum() < 0) throw new IllegalArgumentException("Cuota inferior al interés.");
                    capital = capital.add(cc);
                    interes = interes.add(ic);
                    restante = restante.subtract(cc);
                }
            } else {
                for (int i = 0; i < cantidad && restante.signum() > 0; i++) {
                    BigDecimal cc = numero(f, pagadas + i == 0
                            ? "valor_primera_cuota" : "valor_cuota_maestro").min(restante);
                    capital = capital.add(cc);
                    restante = restante.subtract(cc);
                }
                int d;
                if ("A".equals(modalidad)) {
                    int transcurridos = dias(fecha(f, "intereses_pagados_hasta"), corte);
                    d = !corte.isBefore(finalCredito) ? Math.max(0, transcurridos)
                            : Math.max(0, Math.floorDiv(transcurridos, periodo * 30)) * periodo * 30;
                } else if ("V".equals(modalidad)) {
                    d = Math.max(0, dias(fecha(f, "ultima_fecha_interes"), corte));
                } else {
                    throw new IllegalArgumentException("Modalidad desconocida.");
                }
                interes = saldo.multiply(tasa, MC).multiply(BigDecimal.valueOf(d), MC)
                        .divide(new BigDecimal("36000"), MC).setScale(0, RoundingMode.HALF_UP);
            }
            if (!corte.isBefore(finalCredito)) capital = saldo;
            // Mora simple sobre el saldo (fija) o capital vencido (variable).
            int diasMora = numero(f, "dias_mora").intValueExact();
            BigDecimal tasaMora = numero(f, "tasa_mora_nominal_anual");
            BigDecimal baseMora = fija ? saldo : capital;
            BigDecimal mora = BigDecimal.ZERO;
            if (diasMora > (fija || "V".equals(modalidad) ? 1 : 0)) {
                mora = baseMora.multiply(tasaMora, MC)
                        .multiply(BigDecimal.valueOf(diasMora), MC)
                        .divide(new BigDecimal("36000"), MC)
                        .setScale(0, RoundingMode.HALF_EVEN);
            }
            f.put("interes_moratorio_estimado", mora);
            f.put("total_vencido", capital.add(interes).add(mora));
            f.put("total_obligacion", saldo.add(interes).add(mora));
            f.put("capital_vencido", capital);
            f.put("interes_corriente_estimado", interes);
            f.put("subtotal_estimado", capital.add(interes));
            f.put("alerta_calculo", null);
        } catch (IllegalArgumentException | ArithmeticException ex) {
            f.put("interes_moratorio_estimado", null);
            f.put("total_vencido", null);
            f.put("total_obligacion", null);
            f.put("capital_vencido", null);
            f.put("interes_corriente_estimado", null);
            f.put("subtotal_estimado", null);
            f.put("alerta_calculo", ex.getMessage());
        }
    }

    private static BigDecimal numero(Map<String, Object> f, String campo) {
        Object valor = f.get(campo);
        if (valor == null) throw new IllegalArgumentException("Falta " + campo);
        BigDecimal n = new BigDecimal(valor.toString());
        if (n.signum() < 0) throw new IllegalArgumentException("Valor negativo: " + campo);
        return n;
    }

    private static LocalDate fecha(Map<String, Object> f, String campo) {
        Object valor = f.get(campo);
        if (valor instanceof LocalDate d) return d;
        if (valor instanceof java.sql.Date d) return d.toLocalDate();
        throw new IllegalArgumentException("Fecha inválida: " + campo);
    }

    private static int dias(LocalDate desde, LocalDate hasta) {
        return (hasta.getYear() - desde.getYear()) * 360
                + (hasta.getMonthValue() - desde.getMonthValue()) * 30
                + Math.min(hasta.getDayOfMonth(), 30) - Math.min(desde.getDayOfMonth(), 30);
    }
}
