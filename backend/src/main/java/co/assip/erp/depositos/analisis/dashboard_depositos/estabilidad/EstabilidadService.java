package co.assip.erp.depositos.analisis.dashboard_depositos.estabilidad;

import co.assip.erp.depositos.analisis.dashboard_depositos.estabilidad.dto.*;
import co.assip.erp.depositos.analisis.dashboard_depositos.estabilidad.dto.EstabilidadResponseDTO.*;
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
public class EstabilidadService {
    private final EstabilidadRepository repository;
    private final EstabilidadExcelService excel;
    private static final BigDecimal CERO = BigDecimal.ZERO;
    private static final MathContext MC = MathContext.DECIMAL128;

    public record Exportacion(EstabilidadResponseDTO resumen, byte[] archivo) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public EstabilidadResponseDTO consultar(EstabilidadRequestDTO r) {
        return calcular(r);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Exportacion exportar(EstabilidadRequestDTO r) throws java.io.IOException {
        var resumen = calcular(r);
        return new Exportacion(resumen, excel.generar(resumen));
    }

    private EstabilidadResponseDTO calcular(EstabilidadRequestDTO r) {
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
        LocalDate inicio = YearMonth.from(fin).minusMonths(r.meses()).atEndOfMonth();
        String filtro = r.codigoForma() == null || r.codigoForma().isBlank()
                ? "TODAS" : r.codigoForma().trim();
        Map<String, List<Punto>> datos = new TreeMap<>();
        Map<String, String> nombres = new TreeMap<>();
        for (var fila : repository.diario(inicio, fin, agencias)) {
            String codigo = fila.get("codigo").toString();
            nombres.put(codigo, fila.get("nombre").toString());
            datos.computeIfAbsent(codigo, k -> new ArrayList<>()).add(new Punto(
                    LocalDate.parse(fila.get("fecha").toString()), valor(fila, "saldo"),
                    valor(fila, "entradas"), valor(fila, "salidas"),
                    ((Number) fila.get("cantidad")).longValue()));
        }
        if (!filtro.equals("TODAS") && !datos.containsKey(filtro)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Forma de ahorro inválida");
        }
        List<Serie> formas = new ArrayList<>();
        for (var entrada : datos.entrySet()) {
            if (filtro.equals("TODAS") || filtro.equals(entrada.getKey())) {
                formas.add(serie(entrada.getKey(), nombres.get(entrada.getKey()), entrada.getValue()));
            }
        }
        List<Serie> grupos = filtro.equals("TODAS") ? List.of(
                serie("APORTES", "APORTES SOCIALES", agrupar(datos, inicio, fin, 1)),
                serie("CAPTACIONES", "CAPTACIONES DE AHORRO", agrupar(datos, inicio, fin, 2)),
                serie("TOTAL", "TOTAL RECURSOS", agrupar(datos, inicio, fin, 0))) : List.copyOf(formas);
        return new EstabilidadResponseDTO(repository.agencia(agencias), inicio, fin,
                filtro, grupos, List.copyOf(formas));
    }

    // Se suman los saldos de cada día antes de calcular los indicadores consolidados.
    private List<Punto> agrupar(Map<String, List<Punto>> datos, LocalDate inicio,
                                LocalDate fin, int grupo) {
        List<Punto> resultado = new ArrayList<>();
        int indice = 0;
        for (LocalDate fecha = inicio; !fecha.isAfter(fin); fecha = fecha.plusDays(1)) {
            BigDecimal saldo = CERO, entradas = CERO, salidas = CERO;
            long cantidad = 0;
            for (var e : datos.entrySet()) {
                boolean aporte = e.getKey().equals("01");
                if ((grupo == 1 && !aporte) || (grupo == 2 && aporte)) {
                    continue;
                }
                Punto p = e.getValue().get(indice);
                saldo = saldo.add(p.saldo());
                entradas = entradas.add(p.entradas());
                salidas = salidas.add(p.salidas());
                cantidad += p.movimientos();
            }
            resultado.add(new Punto(fecha, saldo, entradas, salidas, cantidad));
            indice++;
        }
        return resultado;
    }

    private Serie serie(String codigo, String nombre, List<Punto> dias) {
        BigDecimal inicial = dias.get(0).saldo();
        BigDecimal cierre = dias.get(dias.size() - 1).saldo();
        BigDecimal suma = CERO, minimo = inicial, maximo = inicial;
        BigDecimal entradas = CERO, salidas = CERO;
        for (Punto p : dias) {
            suma = suma.add(p.saldo());
            minimo = minimo.min(p.saldo());
            maximo = maximo.max(p.saldo());
            entradas = entradas.add(p.entradas());
            salidas = salidas.add(p.salidas());
        }
        BigDecimal promedio = suma.divide(BigDecimal.valueOf(dias.size()), MC);
        BigDecimal cuadrados = CERO;
        for (Punto p : dias) {
            cuadrados = cuadrados.add(p.saldo().subtract(promedio).pow(2, MC));
        }
        BigDecimal desviacion = cuadrados.divide(BigDecimal.valueOf(dias.size()), MC).sqrt(MC);
        List<Mes> meses = new ArrayList<>();
        meses.add(new Mes(dias.get(0).fecha(), inicial, inicial, CERO, CERO, CERO, null, 0));
        BigDecimal base = inicial, e = CERO, s = CERO, caida = CERO;
        long cantidad = 0, disminuciones = 0;
        for (int i = 1; i < dias.size(); i++) {
            Punto p = dias.get(i);
            e = e.add(p.entradas());
            s = s.add(p.salidas());
            cantidad += p.movimientos();
            if (p.fecha().getDayOfMonth() == p.fecha().lengthOfMonth() || i == dias.size() - 1) {
                BigDecimal variacion = p.saldo().subtract(base);
                BigDecimal porcentaje = porcentaje(variacion, base);
                if (variacion.signum() < 0) {
                    disminuciones++;
                    if (porcentaje != null) caida = caida.min(porcentaje);
                }
                meses.add(new Mes(p.fecha(), base, p.saldo(), e, s, variacion, porcentaje, cantidad));
                base = p.saldo();
                e = CERO;
                s = CERO;
                cantidad = 0;
            }
        }
        BigDecimal variacion = cierre.subtract(inicial);
        return new Serie(codigo, nombre, dias.size(), inicial, cierre, redondear(promedio),
                minimo, maximo, redondear(desviacion), porcentaje(desviacion, promedio),
                porcentaje(minimo, promedio), variacion, porcentaje(variacion, inicial),
                entradas, salidas, caida, disminuciones, List.copyOf(meses), List.copyOf(dias));
    }

    private BigDecimal valor(Map<String, Object> fila, String campo) {
        return new BigDecimal(fila.get(campo).toString());
    }

    private BigDecimal redondear(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal porcentaje(BigDecimal valor, BigDecimal base) {
        return base.signum() <= 0 ? null : valor.multiply(BigDecimal.valueOf(100))
                .divide(base, 2, RoundingMode.HALF_UP);
    }
}
