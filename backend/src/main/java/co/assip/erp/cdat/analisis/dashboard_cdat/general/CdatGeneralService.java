package co.assip.erp.cdat.analisis.dashboard_cdat.general;

import co.assip.erp.seguridad.sesion.SecurityUtils;
import co.assip.erp.cdat.analisis.dashboard_cdat.general.dto.*;
import co.assip.erp.cdat.analisis.dashboard_cdat.general.dto.CdatGeneralResponseDTO.*;
import co.assip.erp.cdat.analisis.dashboard_cdat.general.CdatGeneralRepository.Certificado;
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
public class CdatGeneralService {
    private final CdatGeneralRepository repository;
    private final CdatGeneralExcelService excel;

    public record Exportacion(CdatGeneralResponseDTO datos, byte[] archivo) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CdatGeneralResponseDTO consultar(CdatGeneralRequestDTO r) {
        return calcular(r);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Exportacion exportar(CdatGeneralRequestDTO r) throws java.io.IOException {
        var datos = calcular(r);
        return new Exportacion(datos, excel.generar(datos));
    }

    private CdatGeneralResponseDTO calcular(CdatGeneralRequestDTO r) {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Bogota"));
        if (r == null || r.fechaCorte() == null || r.meses() == null
                || r.meses() < 1 || r.meses() > 36 || r.fechaCorte().isAfter(hoy)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros inválidos");
        }
        List<Integer> agencias = SecurityUtils.getAgencias().stream().distinct().toList();
        boolean todas = r.idAgencia() == null || r.idAgencia() == 0;
        if (agencias.isEmpty() || (!todas && !agencias.contains(r.idAgencia()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        if (!todas) {
            agencias = List.of(r.idAgencia());
        }
        LocalDate corte = r.fechaCorte();
        boolean actual = corte.equals(hoy);
        if (!actual && !repository.cierreCompleto(corte, agencias)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "No existe cierre generado completo para la fecha y agencias seleccionadas");
        }
        var base = repository.certificados(corte, agencias, actual);
        BigDecimal capital = capital(base);
        var plazos = base.stream().filter(c -> c.plazo() != null).toList();
        BigDecimal plazo = dividir(plazos.stream().map(c -> BigDecimal.valueOf(c.plazo()))
                .reduce(BigDecimal.ZERO, BigDecimal::add), BigDecimal.valueOf(plazos.size()));
        var resumen = new Resumen(base.size(), base.stream().map(Certificado::titular)
                .filter(Objects::nonNull).distinct().count(), capital, tasa(base), plazo,
                dividir(capital, BigDecimal.valueOf(base.size())));
        List<Punto> tendencia = new ArrayList<>();
        for (int i = r.meses() - 1; i >= 0; i--) {
            LocalDate fecha = i == 0 ? corte : YearMonth.from(corte).minusMonths(i).atEndOfMonth();
            if (fecha.equals(corte)) {
                tendencia.add(new Punto(fecha, actual ? "ACTUAL" : "CIERRE", (long) base.size(), capital));
            } else if (repository.cierreCompleto(fecha, agencias)) {
                var datos = repository.certificados(fecha, agencias, false);
                tendencia.add(new Punto(fecha, "CIERRE", (long) datos.size(), capital(datos)));
            } else {
                tendencia.add(new Punto(fecha, "SIN CIERRE COMPLETO", null, null));
            }
        }
        var proximos = base.stream().filter(c -> c.vencimiento() != null
                && !c.vencimiento().isBefore(corte) && !c.vencimiento().isAfter(corte.plusDays(30))).toList();
        return new CdatGeneralResponseDTO(todas ? "TODAS LAS AUTORIZADAS" : repository.nombreAgencia(r.idAgencia()),
                corte, actual ? "ACTUAL" : "CIERRE", resumen,
                grupos(base, Certificado::agencia), gruposPlazo(base),
                grupos(base, this::rangoTasa), grupos(proximos, c -> {
                    long dias = java.time.temporal.ChronoUnit.DAYS.between(corte, c.vencimiento());
                    return dias == 0 ? "HOY" : dias <= 10 ? "1 A 10 DÍAS" : dias <= 20 ? "11 A 20 DÍAS" : "21 A 30 DÍAS";
                }), tendencia);
    }

    private static final List<String> RANGOS_PLAZO = List.of(
            "HASTA 3 MESES",
            "MÁS DE 3 HASTA 6 MESES",
            "MÁS DE 6 HASTA 9 MESES",
            "MÁS DE 9 HASTA 12 MESES",
            "MAYOR A 12 MESES",
            "SIN PLAZO VÁLIDO");

    private String rangoPlazo(Certificado c) {
        Integer plazo = c.plazo();
        if (plazo == null || plazo <= 0) return RANGOS_PLAZO.get(5);
        if (plazo <= 3) return RANGOS_PLAZO.get(0);
        if (plazo <= 6) return RANGOS_PLAZO.get(1);
        if (plazo <= 9) return RANGOS_PLAZO.get(2);
        if (plazo <= 12) return RANGOS_PLAZO.get(3);
        return RANGOS_PLAZO.get(4);
    }

    private List<Grupo> gruposPlazo(List<Certificado> base) {
        BigDecimal total = capital(base);
        List<Grupo> resultado = new ArrayList<>();
        for (String rango : RANGOS_PLAZO) {
            var certificados = base.stream()
                    .filter(c -> rango.equals(rangoPlazo(c))).toList();
            if (rango.equals(RANGOS_PLAZO.get(5)) && certificados.isEmpty()) {
                continue;
            }
            BigDecimal saldo = capital(certificados);
            resultado.add(new Grupo(rango, certificados.size(), saldo,
                    tasa(certificados), dividir(saldo.multiply(BigDecimal.valueOf(100)), total)));
        }
        return resultado;
    }

    private String rangoTasa(Certificado c) {
        if (c.tasa().compareTo(BigDecimal.valueOf(5)) <= 0) return "HASTA 5%";
        if (c.tasa().compareTo(BigDecimal.valueOf(8)) <= 0) return "MÁS DE 5 HASTA 8%";
        if (c.tasa().compareTo(BigDecimal.TEN) <= 0) return "MÁS DE 8 HASTA 10%";
        return "MÁS DE 10%";
    }

    private List<Grupo> grupos(List<Certificado> base, Function<Certificado, String> clasificar) {
        Map<String, List<Certificado>> grupos = new TreeMap<>();
        for (Certificado c : base) {
            grupos.computeIfAbsent(clasificar.apply(c), k -> new ArrayList<>()).add(c);
        }
        BigDecimal total = capital(base);
        return grupos.entrySet().stream().map(e -> new Grupo(e.getKey(), e.getValue().size(),
                capital(e.getValue()), tasa(e.getValue()),
                dividir(capital(e.getValue()).multiply(BigDecimal.valueOf(100)), total))).toList();
    }

    private BigDecimal capital(List<Certificado> base) {
        return base.stream().map(Certificado::capital).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal tasa(List<Certificado> base) {
        return dividir(base.stream().map(c -> c.capital().multiply(c.tasa()))
                .reduce(BigDecimal.ZERO, BigDecimal::add), capital(base));
    }

    private BigDecimal dividir(BigDecimal a, BigDecimal b) {
        return b.signum() == 0 ? null : a.divide(b, 4, RoundingMode.HALF_UP);
    }
}
