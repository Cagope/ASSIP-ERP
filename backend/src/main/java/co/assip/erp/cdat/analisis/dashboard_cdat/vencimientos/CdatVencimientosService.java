package co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos;

import co.assip.erp.seguridad.sesion.SecurityUtils;
import co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos.dto.*;
import co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos.dto.CdatVencimientosResponseDTO.*;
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
public class CdatVencimientosService {
    private final CdatVencimientosRepository repository;
    private final CdatVencimientosExcelService excel;

    public record Exportacion(CdatVencimientosResponseDTO datos, byte[] archivo) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CdatVencimientosResponseDTO consultar(CdatVencimientosRequestDTO r) {
        return calcular(r);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Exportacion exportar(CdatVencimientosRequestDTO r) throws java.io.IOException {
        var datos = calcular(r);
        return new Exportacion(datos, excel.generar(datos));
    }

    private CdatVencimientosResponseDTO calcular(CdatVencimientosRequestDTO r) {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Bogota"));
        if (r == null || r.fechaCorte() == null || r.horizonteDias() == null
                || !List.of(30, 60, 90, 180, 365).contains(r.horizonteDias()) || r.fechaCorte().isAfter(hoy)) {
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
        BigDecimal total = capital(base);
        var detalle = base.stream()
                .filter(c -> c.diasParaVencer() != null && c.diasParaVencer() <= r.horizonteDias())
                .sorted(Comparator.comparing(Certificado::fechaVencimiento).thenComparing(Certificado::codigoCdat))
                .toList();
        BigDecimal vencido = capital(base.stream().filter(c -> c.diasParaVencer() != null && c.diasParaVencer() < 0).toList());
        BigDecimal hoyCapital = capital(base.stream().filter(c -> Objects.equals(c.diasParaVencer(), 0L)).toList());
        BigDecimal noventa = proximos(base, 90);
        var resumen = new Resumen(total, vencido, proximos(base, 7), proximos(base, 30),
                proximos(base, 60), noventa, detalle.size(), detalle.stream().map(Certificado::titular)
                .filter(Objects::nonNull).distinct().count(), porcentaje(noventa, total), hoyCapital,
                capital(base.stream().filter(c -> c.diasParaVencer() == null).toList()));

        List<Grupo> horizontes = new ArrayList<>();
        for (String rango : List.of("VENCIDOS", "HOY", "1 A 7 DÍAS", "8 A 30 DÍAS", "31 A 60 DÍAS",
                "61 A 90 DÍAS", "91 A 180 DÍAS", "181 A 365 DÍAS", "MÁS DE 365 DÍAS", "SIN FECHA")) {
            horizontes.add(grupo(rango, base.stream().filter(c -> rango.equals(rango(c))).toList(), total));
        }
        List<Grupo> mensual = new ArrayList<>();
        for (YearMonth mes = YearMonth.from(corte); !mes.isAfter(YearMonth.from(corte.plusDays(r.horizonteDias()))); mes = mes.plusMonths(1)) {
            YearMonth periodo = mes;
            mensual.add(grupo(mes.toString(), detalle.stream().filter(c -> c.diasParaVencer() >= 0
                    && YearMonth.from(c.fechaVencimiento()).equals(periodo)).toList(), total));
        }
        Map<String, List<Certificado>> porAgencia = new TreeMap<>();
        for (Certificado c : detalle) {
            porAgencia.computeIfAbsent(c.agencia(), k -> new ArrayList<>()).add(c);
        }
        var gruposAgencia = porAgencia.entrySet().stream().map(e -> grupo(e.getKey(), e.getValue(), total)).toList();
        return new CdatVencimientosResponseDTO(todas ? "TODAS LAS AUTORIZADAS" : repository.nombreAgencia(r.idAgencia()),
                corte, actual ? "ACTUAL" : "CIERRE", r.horizonteDias(), resumen, horizontes, gruposAgencia, mensual, detalle);
    }

    private String rango(Certificado c) {
        Long d = c.diasParaVencer();
        if (d == null) return "SIN FECHA";
        if (d < 0) return "VENCIDOS";
        if (d == 0) return "HOY";
        if (d <= 7) return "1 A 7 DÍAS";
        if (d <= 30) return "8 A 30 DÍAS";
        if (d <= 60) return "31 A 60 DÍAS";
        if (d <= 90) return "61 A 90 DÍAS";
        if (d <= 180) return "91 A 180 DÍAS";
        if (d <= 365) return "181 A 365 DÍAS";
        return "MÁS DE 365 DÍAS";
    }

    private BigDecimal proximos(List<Certificado> base, int dias) {
        return capital(base.stream().filter(c -> c.diasParaVencer() != null
                && c.diasParaVencer() >= 0 && c.diasParaVencer() <= dias).toList());
    }

    private Grupo grupo(String nombre, List<Certificado> datos, BigDecimal total) {
        BigDecimal valor = capital(datos);
        return new Grupo(nombre, datos.size(), valor, porcentaje(valor, total));
    }

    private BigDecimal capital(List<Certificado> datos) {
        return datos.stream().map(Certificado::saldoActual).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal porcentaje(BigDecimal valor, BigDecimal total) {
        return total.signum() == 0 ? null : valor.multiply(BigDecimal.valueOf(100)).divide(total, 4, RoundingMode.HALF_UP);
    }
}
