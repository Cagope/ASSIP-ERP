package co.assip.erp.tesoreria.informes.concentracionbancaria;

import co.assip.erp.tesoreria.informes.concentracionbancaria.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ConcentracionBancariaService {
    private final ConcentracionBancariaRepository repository;

    private List<Integer> autorizadas(Integer agencia) {
        var ids = SecurityUtils.getAgencias().stream().distinct().toList();
        if (ids.isEmpty() || (agencia != null && agencia != 0 && !ids.contains(agencia))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada.");
        }
        return agencia == null || agencia == 0 ? ids : List.of(agencia);
    }

    public List<Map<String, Object>> agencias() {
        return repository.agencias(autorizadas(null));
    }

    public ConcentracionBancariaResponseDTO consultar(ConcentracionBancariaRequestDTO request) {
        var corte = request.getFechaCorte();
        String grupo = "1110";
        String modalidad = request.getModalidad() == null ? "RESUMIDO" : request.getModalidad();
        if (corte == null || corte.isAfter(LocalDate.now())
                || !List.of("RESUMIDO", "DETALLADO").contains(modalidad)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros no válidos.");
        }
        var ids = autorizadas(request.getIdAgencia());
        var agencias = repository.agencias(ids);
        var todas = repository.cuentas(ids, corte);
        var alertas = new ArrayList<String>();
        boolean sinBase = false;
        boolean provisional = false;
        for (var agencia : agencias) {
            var registros = todas.stream()
                    .filter(c -> Objects.equals(c.get("id_agencia"), agencia.get("id_agencia")))
                    .toList();
            if (registros.isEmpty() || registros.stream().anyMatch(c -> c.get("saldo") == null)) {
                sinBase = true;
                alertas.add("Agencia " + agencia.get("codigo_agencia") + ": sin base contable disponible.");
            } else if (registros.stream().anyMatch(c -> "PROVISIONAL".equals(c.get("estado")))) {
                provisional = true;
                alertas.add("Agencia " + agencia.get("codigo_agencia") + ": saldo provisional.");
            }
        }
        var cuentas = todas.stream()
                .filter(c -> c.get("codigo_cuenta").toString().startsWith(grupo))
                .filter(c -> c.get("saldo") != null && saldo(c).signum() != 0)
                .toList();
        BigDecimal total = cuentas.stream().map(this::saldo).reduce(BigDecimal.ZERO, BigDecimal::add);
        var bancos = resumir(cuentas);
        var detalle = new ArrayList<Map<String, Object>>();
        for (var cuenta : cuentas) {
            var fila = new LinkedHashMap<String, Object>(cuenta);
            fila.put("participacion", porcentaje(saldo(fila), total));
            detalle.add(fila);
        }
        boolean calculable = !sinBase && total.signum() > 0
                && bancos.stream().allMatch(b -> saldo(b).signum() >= 0);
        BigDecimal hhi = calculable ? bancos.stream()
                .map(b -> porcentaje(saldo(b), total).pow(2))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, java.math.RoundingMode.HALF_UP) : null;
        BigDecimal top1 = calculable ? porcentaje(saldo(bancos.get(0)), total) : null;
        BigDecimal top2 = calculable ? porcentaje(bancos.stream().limit(2)
                .map(this::saldo).reduce(BigDecimal.ZERO, BigDecimal::add), total) : null;
        if (!calculable) {
            alertas.add("Índices de concentración no calculables: base incompleta, saldo total no positivo o banco con saldo negativo.");
        }
        for (var banco : bancos) {
            banco.put("participacion", calculable ? porcentaje(saldo(banco), total) : null);
        }
        if (!calculable) detalle.forEach(f -> f.put("participacion", null));
        var filas = modalidad.equals("DETALLADO") ? detalle : bancos;
        return new ConcentracionBancariaResponseDTO(corte, grupo, modalidad,
                sinBase ? "SIN_BASE" : provisional ? "PROVISIONAL" : "CERRADO",
                total, agencias, detalle, filas, alertas, bancos, hhi, top1, top2,
                corte.withDayOfMonth(1).minusDays(1),
                repository.cuentas(ids, corte.withDayOfMonth(1).minusDays(1)).stream()
                        .filter(c -> c.get("codigo_cuenta").toString().startsWith(grupo))
                        .toList(), repository.historico(ids, corte));
    }

    // Exportación conjunta: una sola transacción de lectura para todos los auxiliares.
    public List<Map<String, Object>> auxiliares(ConcentracionBancariaRequestDTO request) {
        var informe = consultar(request);
        var resultado = new ArrayList<Map<String, Object>>();
        for (var cuenta : informe.cuentas()) {
            resultado.add(auxiliar(
                    ((Number) cuenta.get("id_agencia")).intValue(),
                    ((Number) cuenta.get("id_catalogo_cuenta")).intValue(),
                    informe.fechaCorte()));
        }
        return resultado;
    }

    private BigDecimal porcentaje(BigDecimal valor, BigDecimal total) {
        return total.signum() <= 0 ? null : valor.multiply(BigDecimal.valueOf(100))
                .divide(total, 10, java.math.RoundingMode.HALF_UP);
    }

    private BigDecimal saldo(Map<String, Object> fila) {
        return (BigDecimal) fila.get("saldo");
    }

    // Consolidación por entidad bancaria según jerarquía contable.
    private List<Map<String, Object>> resumir(List<Map<String, Object>> cuentas) {
        Map<String, Map<String, Object>> resumen = new TreeMap<>();
        for (var cuenta : cuentas) {
            String codigo = String.valueOf(cuenta.get("grupo"));
            var fila = resumen.computeIfAbsent(codigo, clave -> {
                Map<String, Object> nueva = new LinkedHashMap<>();
                nueva.put("codigo_cuenta", clave);
                nueva.put("nombre_cuenta", cuenta.get("nombre_banco"));
                nueva.put("nombre_banco", cuenta.get("nombre_banco"));
                nueva.put("grupo", cuenta.get("grupo"));
                nueva.put("saldo", BigDecimal.ZERO);
                return nueva;
            });
            fila.put("saldo", saldo(fila).add(saldo(cuenta)));
        }
        return resumen.values().stream()
                .filter(f -> saldo(f).signum() != 0)
                .sorted(Comparator.comparing(this::saldo).reversed())
                .toList();
    }

    public Map<String, Object> auxiliar(Integer agencia, Integer cuenta, LocalDate corte) {
        if (agencia == null || agencia <= 0 || cuenta == null || cuenta <= 0
                || corte == null || corte.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros del auxiliar no válidos.");
        }
        autorizadas(agencia);
        var bases = repository.baseAuxiliar(agencia, cuenta, corte);
        if (bases.size() != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cuenta no disponible.");
        }
        var base = bases.get(0);
        if (base.get("fecha_cierre") == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No existe cierre firme anterior al corte.");
        }
        LocalDate fechaBase = LocalDate.parse(base.get("fecha_cierre").toString());
        BigDecimal inicial = (BigDecimal) base.get("saldo_inicial");
        BigDecimal acumulado = inicial;
        BigDecimal debitos = BigDecimal.ZERO;
        BigDecimal creditos = BigDecimal.ZERO;
        var movimientos = new ArrayList<Map<String, Object>>();
        for (var movimiento : repository.movimientos(agencia, cuenta, fechaBase, corte)) {
            BigDecimal debito = (BigDecimal) movimiento.get("valor_debito");
            BigDecimal credito = (BigDecimal) movimiento.get("valor_credito");
            debitos = debitos.add(debito);
            creditos = creditos.add(credito);
            acumulado = acumulado.add(debito).subtract(credito);
            var fila = new LinkedHashMap<>(movimiento);
            fila.put("saldo_acumulado", acumulado);
            movimientos.add(fila);
        }
        var actual = repository.cuentas(List.of(agencia), corte).stream()
                .filter(c -> Objects.equals(c.get("id_catalogo_cuenta"), cuenta))
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        BigDecimal saldoInforme = (BigDecimal) actual.get("saldo");
        var resultado = new LinkedHashMap<String, Object>(base);
        resultado.put("fecha_inicial", fechaBase.plusDays(1));
        resultado.put("fecha_corte", corte);
        resultado.put("total_debitos", debitos);
        resultado.put("total_creditos", creditos);
        resultado.put("saldo_final", acumulado);
        resultado.put("saldo_informe", saldoInforme);
        resultado.put("diferencia", saldoInforme == null ? null : acumulado.subtract(saldoInforme));
        resultado.put("estado", actual.get("estado"));
        resultado.put("movimientos", movimientos);
        return resultado;
    }

}
