package co.assip.erp.depositos.analisis.dashboard_depositos.base_social;

import co.assip.erp.depositos.analisis.dashboard_depositos.base_social.dto.*;
import co.assip.erp.depositos.analisis.dashboard_depositos.base_social.dto.BaseSocialResponseDTO.Punto;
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
public class BaseSocialService {
    private final BaseSocialRepository repository;
    private final BaseSocialExcelService excel;

    private record Periodo(LocalDate inicio, LocalDate fin, String modalidad,
                           List<Integer> agencias) {}
    public record Exportacion(BaseSocialResponseDTO resumen, byte[] archivo) {}

    private Periodo periodo(BaseSocialRequestDTO r) {
        if (r == null || r.ano() == null || r.ano() < 1900 || r.ano() > LocalDate.now().getYear()
                || !("ANUAL".equals(r.modalidad()) || "MENSUAL".equals(r.modalidad()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros inválidos");
        }
        boolean mensual = "MENSUAL".equals(r.modalidad());
        if (mensual && (r.mes() == null || r.mes() < 1 || r.mes() > 12)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mes inválido");
        }
        LocalDate primero = LocalDate.of(r.ano(), mensual ? r.mes() : 1, 1);
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Bogota"));
        if (primero.isAfter(hoy)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Período futuro");
        }
        LocalDate fin = mensual ? primero.plusMonths(1).minusDays(1) : primero.plusYears(1).minusDays(1);
        List<Integer> ids = SecurityUtils.getAgencias().stream().distinct().toList();
        if (ids.isEmpty() || (r.idAgencia() != null && r.idAgencia() != 0 && !ids.contains(r.idAgencia()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        return new Periodo(primero.minusDays(1), fin.isAfter(hoy) ? hoy : fin, r.modalidad(),
                r.idAgencia() == null || r.idAgencia() == 0 ? ids : List.of(r.idAgencia()));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseSocialResponseDTO consultar(BaseSocialRequestDTO request) {
        return calcular(periodo(request));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Exportacion exportar(BaseSocialRequestDTO request) throws java.io.IOException {
        Periodo p = periodo(request);
        BaseSocialResponseDTO resumen = calcular(p);
        return new Exportacion(resumen, excel.generar(resumen,
                repository.detalle(p.inicio(), p.fin(), p.agencias())));
    }

    private BaseSocialResponseDTO calcular(Periodo p) {
        List<Punto> diarios = new ArrayList<>();
        for (var fila : repository.evolucion(p.inicio(), p.fin(), p.agencias())) {
            long asociados = numero(fila, "asociados");
            BigDecimal saldo = new BigDecimal(fila.get("saldo").toString());
            diarios.add(new Punto(LocalDate.parse(fila.get("fecha").toString()), asociados, saldo,
                    dividir(saldo, asociados), numero(fila, "ingresos"),
                    numero(fila, "reingresos"), numero(fila, "salidas")));
        }
        Punto inicial = diarios.get(0);
        Punto cierre = diarios.get(diarios.size() - 1);
        long ingresos = diarios.stream().mapToLong(Punto::ingresos).sum();
        long reingresos = diarios.stream().mapToLong(Punto::reingresos).sum();
        long salidas = diarios.stream().mapToLong(Punto::salidas).sum();
        long neto = cierre.asociados() - inicial.asociados();
        List<Punto> evolucion = diarios;
        // La modalidad anual muestra cierres mensuales y suma eventos diarios.
        if ("ANUAL".equals(p.modalidad())) {
            evolucion = new ArrayList<>();
            evolucion.add(inicial);
            long i = 0, r = 0, s = 0;
            for (int n = 1; n < diarios.size(); n++) {
                Punto d = diarios.get(n);
                i += d.ingresos(); r += d.reingresos(); s += d.salidas();
                if (d.fecha().getDayOfMonth() == d.fecha().lengthOfMonth() || n == diarios.size() - 1) {
                    evolucion.add(new Punto(d.fecha(), d.asociados(), d.saldoAportes(), d.aportePromedio(), i, r, s));
                    i = 0; r = 0; s = 0;
                }
            }
        }
        return new BaseSocialResponseDTO(p.inicio(), p.fin(), p.modalidad(), repository.agencia(p.agencias()),
                inicial, cierre, ingresos, reingresos, salidas, neto,
                cierre.saldoAportes().subtract(inicial.saldoAportes()),
                dividir(BigDecimal.valueOf(neto).multiply(BigDecimal.valueOf(100)), inicial.asociados()),
                List.copyOf(evolucion));
    }

    private long numero(Map<String, Object> fila, String campo) {
        return ((Number) fila.get(campo)).longValue();
    }

    private BigDecimal dividir(BigDecimal valor, long divisor) {
        return divisor == 0 ? BigDecimal.ZERO : valor.divide(BigDecimal.valueOf(divisor), 2, RoundingMode.HALF_UP);
    }
}
