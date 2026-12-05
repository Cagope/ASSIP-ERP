package co.assip.erp.depositos.analisis.dashboard_depositos.costo_financiero;

import co.assip.erp.depositos.analisis.dashboard_depositos.costo_financiero.dto.*;
import co.assip.erp.depositos.analisis.dashboard_depositos.costo_financiero.dto.CostoFinancieroResponseDTO.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.*;
import java.math.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CostoFinancieroService {
    private final CostoFinancieroRepository repository;
    private final CostoFinancieroExcelService excel;
    private static final BigDecimal CERO = BigDecimal.ZERO;

    public record Exportacion(CostoFinancieroResponseDTO resumen, byte[] archivo) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CostoFinancieroResponseDTO consultar(CostoFinancieroRequestDTO r) {
        return calcular(r);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Exportacion exportar(CostoFinancieroRequestDTO r) throws java.io.IOException {
        var resumen = calcular(r);
        return new Exportacion(resumen, excel.generar(resumen));
    }

    private record Punto(LocalDate fecha, BigDecimal saldo,
                         BigDecimal intereses, BigDecimal retencion) {}

    private CostoFinancieroResponseDTO calcular(CostoFinancieroRequestDTO r) {
        if (r == null || r.fechaCorte() == null || r.meses() == null
                || r.meses() < 1 || r.meses() > 36
                || r.fechaCorte().isAfter(LocalDate.now(ZoneId.of("America/Bogota")))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros inválidos");
        }
        List<Integer> agencias = SecurityUtils.getAgencias().stream().distinct().toList();
        if (agencias.isEmpty() || (r.idAgencia() != null && r.idAgencia() != 0
                && !agencias.contains(r.idAgencia()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        if (r.idAgencia() != null && r.idAgencia() != 0) {
            agencias = List.of(r.idAgencia());
        }
        LocalDate fin = r.fechaCorte();
        LocalDate inicio = YearMonth.from(fin).minusMonths(r.meses() - 1L).atDay(1);
        String filtro = r.codigoForma() == null || r.codigoForma().isBlank()
                ? "TODAS" : r.codigoForma().trim();
        Map<String, List<Punto>> datos = new TreeMap<>();
        Map<String, String> nombres = new TreeMap<>();
        for (var fila : repository.diario(inicio, fin, agencias)) {
            String codigo = fila.get("codigo").toString();
            nombres.put(codigo, fila.get("nombre").toString());
            datos.computeIfAbsent(codigo, k -> new ArrayList<>()).add(new Punto(
                    LocalDate.parse(fila.get("fecha").toString()), valor(fila, "saldo"),
                    valor(fila, "intereses"), valor(fila, "retencion")));
        }
        if (!filtro.equals("TODAS") && !datos.containsKey(filtro)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Forma de ahorro inválida");
        }
        List<Forma> catalogo = nombres.entrySet().stream()
                .map(e -> new Forma(e.getKey(), e.getValue())).toList();
        Map<LocalDate, Punto> total = new TreeMap<>();
        for (LocalDate fecha = inicio; !fecha.isAfter(fin); fecha = fecha.plusDays(1)) {
            total.put(fecha, new Punto(fecha, CERO, CERO, CERO));
        }
        for (var e : datos.entrySet()) {
            if (!filtro.equals("TODAS") && !filtro.equals(e.getKey())) {
                continue;
            }
            for (Punto p : e.getValue()) {
                total.merge(p.fecha(), p, (a, b) -> new Punto(a.fecha(),
                        a.saldo().add(b.saldo()), a.intereses().add(b.intereses()),
                        a.retencion().add(b.retencion())));
            }
        }
        List<Punto> puntos = new ArrayList<>(total.values());
        String nombre = filtro.equals("TODAS") ? "CAPTACIONES DE AHORRO" : nombres.get(filtro);
        BigDecimal interesesTotal = puntos.stream().map(Punto::intereses).reduce(CERO, BigDecimal::add);
        Indicador resumen = indicador(filtro, nombre, puntos, interesesTotal);
        List<Indicador> mensual = meses(filtro, nombre, puntos, interesesTotal);
        List<Indicador> formas = new ArrayList<>();
        List<Indicador> detalle = new ArrayList<>();
        for (var e : datos.entrySet()) {
            if (filtro.equals("TODAS") || filtro.equals(e.getKey())) {
                formas.add(indicador(e.getKey(), nombres.get(e.getKey()), e.getValue(), interesesTotal));
                detalle.addAll(meses(e.getKey(), nombres.get(e.getKey()), e.getValue(), interesesTotal));
            }
        }
        detalle.sort(Comparator.comparing(Indicador::desde).thenComparing(Indicador::codigo));
        BigDecimal ultimo = mensual.get(mensual.size() - 1).costoAnualizado();
        BigDecimal anterior = mensual.size() > 1 ? mensual.get(mensual.size() - 2).costoAnualizado() : null;
        return new CostoFinancieroResponseDTO(repository.agencia(agencias), inicio, fin, filtro,
                resumen, mensual, formas, detalle, catalogo, ultimo,
                ultimo == null || anterior == null ? null : ultimo.subtract(anterior));
    }

    private List<Indicador> meses(String codigo, String nombre, List<Punto> puntos,
                                  BigDecimal interesesTotal) {
        Map<YearMonth, List<Punto>> grupos = new TreeMap<>();
        for (Punto p : puntos) {
            grupos.computeIfAbsent(YearMonth.from(p.fecha()), k -> new ArrayList<>()).add(p);
        }
        return grupos.values().stream()
                .map(dias -> indicador(codigo, nombre, dias, interesesTotal)).toList();
    }

    // El denominador anualizado es la suma de los saldos diarios, sin redondeo previo.
    private Indicador indicador(String codigo, String nombre, List<Punto> puntos,
                                BigDecimal interesesTotal) {
        BigDecimal saldoDias = CERO;
        BigDecimal intereses = CERO;
        BigDecimal retencion = CERO;
        for (Punto p : puntos) {
            saldoDias = saldoDias.add(p.saldo());
            intereses = intereses.add(p.intereses());
            retencion = retencion.add(p.retencion());
        }
        BigDecimal dias = BigDecimal.valueOf(puntos.size());
        BigDecimal promedio = saldoDias.divide(dias, 2, RoundingMode.HALF_UP);
        return new Indicador(codigo, nombre, puntos.get(0).fecha(),
                puntos.get(puntos.size() - 1).fecha(), puntos.size(), promedio,
                intereses, retencion,
                dividir(intereses.multiply(BigDecimal.valueOf(36500)), saldoDias, 4),
                dividir(intereses.multiply(BigDecimal.valueOf(1000000)).multiply(dias), saldoDias, 2),
                dividir(intereses.multiply(BigDecimal.valueOf(100)), interesesTotal, 4));
    }

    private BigDecimal dividir(BigDecimal numerador, BigDecimal denominador, int escala) {
        return denominador.signum() <= 0 ? null
                : numerador.divide(denominador, escala, RoundingMode.HALF_UP);
    }

    private BigDecimal valor(Map<String, Object> fila, String campo) {
        return new BigDecimal(fila.get(campo).toString());
    }
}
