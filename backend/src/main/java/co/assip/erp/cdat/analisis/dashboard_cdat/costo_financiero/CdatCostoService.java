package co.assip.erp.cdat.analisis.dashboard_cdat.costo_financiero;

import co.assip.erp.seguridad.sesion.SecurityUtils;
import co.assip.erp.cdat.analisis.dashboard_cdat.costo_financiero.dto.*;
import co.assip.erp.cdat.analisis.dashboard_cdat.costo_financiero.dto.CdatCostoResponseDTO.Periodo;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class CdatCostoService {
    private final CdatCostoRepository repository;
    private final CdatCostoExcelService excel;
    public record Exportacion(CdatCostoResponseDTO datos, byte[] archivo) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CdatCostoResponseDTO consultar(CdatCostoRequestDTO r) {
        return calcular(r);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Exportacion exportar(CdatCostoRequestDTO r) throws java.io.IOException {
        var datos = calcular(r);
        return new Exportacion(datos, excel.generar(datos));
    }

    private CdatCostoResponseDTO calcular(CdatCostoRequestDTO r) {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Bogota"));
        if (r == null || r.fechaCorte() == null || r.meses() == null || r.meses() < 1
                || r.meses() > 36 || r.fechaCorte().isAfter(hoy)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros inválidos");
        }
        List<Integer> ids = SecurityUtils.getAgencias().stream().distinct().toList();
        boolean todas = r.idAgencia() == null || r.idAgencia() == 0;
        if (ids.isEmpty() || (!todas && !ids.contains(r.idAgencia()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        if (!todas) ids = List.of(r.idAgencia());
        String nombre = todas ? "TODAS LAS AUTORIZADAS" : repository.nombre(ids.get(0));
        List<Periodo> periodos = new ArrayList<>();
        List<Periodo> agencias = new ArrayList<>();
        for (int i = r.meses() - 1; i >= 0; i--) {
            YearMonth mes = YearMonth.from(r.fechaCorte()).minusMonths(i);
            LocalDate fecha = i == 0 ? r.fechaCorte() : mes.atEndOfMonth();
            List<Periodo> filas = new ArrayList<>();
            for (int id : ids) {
                var saldo = repository.saldo(id, fecha, fecha.equals(hoy));
                var anterior = repository.saldo(id, mes.minusMonths(1).atEndOfMonth(), false);
                var interes = repository.interes(id, mes.atDay(1), fecha);
                BigDecimal capital = saldo == null ? null : saldo.capital();
                BigDecimal promedio = saldo == null || anterior == null || !fecha.equals(mes.atEndOfMonth())
                        ? null : capital.add(anterior.capital()).divide(BigDecimal.valueOf(2));
                String fuente = interes.fuente();
                if (saldo == null || !fecha.equals(mes.atEndOfMonth())) fuente += " - INCOMPLETO";
                filas.add(fila(repository.nombre(id), fecha, capital, promedio,
                        saldo == null ? null : tasa(saldo.ponderado(), capital), interes.valor(), fuente));
            }
            BigDecimal capital = suma(filas, Periodo::capital);
            BigDecimal promedio = suma(filas, Periodo::capitalPromedio);
            BigDecimal intereses = suma(filas, Periodo::intereses);
            BigDecimal ponderado = suma(filas, f -> f.capital() == null || f.tasaNominal() == null
                    ? null : f.capital().multiply(f.tasaNominal()));
            String fuente = String.join(" / ", filas.stream().map(Periodo::fuente).distinct().toList());
            periodos.add(fila(nombre, fecha, capital, promedio, tasa(ponderado, capital), intereses, fuente));
            if (i == 0) agencias.addAll(filas);
        }
        return new CdatCostoResponseDTO(nombre, r.fechaCorte(), periodos, agencias);
    }

    private Periodo fila(String agencia, LocalDate fecha, BigDecimal capital, BigDecimal promedio,
            BigDecimal tasa, BigDecimal interes, String fuente) {
        BigDecimal mensual = fuente.contains("REVISAR") || fuente.contains("INCOMPLETO")
                ? null : ratio(interes, promedio);
        BigDecimal anual = mensual == null ? null : BigDecimal.ONE.add(mensual.movePointLeft(2))
                .pow(12).subtract(BigDecimal.ONE).movePointRight(2).setScale(4, RoundingMode.HALF_UP);
        return new Periodo(agencia, fecha, capital, promedio, tasa, interes, mensual, anual, fuente);
    }

    private BigDecimal tasa(BigDecimal a, BigDecimal b) {
        return a == null || b == null || b.signum() <= 0 ? null : a.divide(b, 4, RoundingMode.HALF_UP);
    }

    private BigDecimal ratio(BigDecimal a, BigDecimal b) {
        return a == null || b == null || b.signum() <= 0 ? null : a.divide(b, 8, RoundingMode.HALF_UP)
                .movePointRight(2).setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal suma(List<Periodo> filas, Function<Periodo, BigDecimal> campo) {
        BigDecimal total = BigDecimal.ZERO;
        for (Periodo fila : filas) {
            BigDecimal valor = campo.apply(fila);
            if (valor == null) return null;
            total = total.add(valor);
        }
        return total;
    }
}
