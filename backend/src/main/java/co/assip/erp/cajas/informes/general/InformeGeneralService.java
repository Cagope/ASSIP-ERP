package co.assip.erp.cajas.informes.general;

import co.assip.erp.cajas.informes.general.dto.InformeGeneralRequestDTO;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

@Service
@RequiredArgsConstructor
public class InformeGeneralService {
    private final InformeGeneralRepository repository;
    private final UsuarioSesionService sesion;

    public List<Map<String, Object>> agencias() {
        sesion.idUsuario();
        return repository.agencias().stream()
            .filter(a -> sesion.perteneceA(((Number) a.get("idAgencia")).intValue())).toList();
    }

    public List<Map<String, Object>> cajas(Integer agencia) {
        sesion.validarAgencia(agencia);
        return repository.cajas(agencia);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Map<String, Object> consultar(InformeGeneralRequestDTO filtro) {
        if (filtro == null || filtro.idAgencia() == null || filtro.fecha() == null) {
            throw new IllegalArgumentException("Seleccione agencia y fecha.");
        }
        sesion.validarAgencia(filtro.idAgencia());
        var cajas = cajas(filtro.idAgencia());
        if (filtro.idCaja() != null && cajas.stream().noneMatch(c ->
                ((Number) c.get("idCaja")).longValue() == filtro.idCaja())) {
            throw new IllegalArgumentException("La caja no pertenece a la agencia.");
        }
        var provisiones = repository.provisiones(filtro.idAgencia(), filtro.fecha(), filtro.idCaja());
        var movimientos = repository.movimientos(filtro.idAgencia(), filtro.fecha(), filtro.idCaja());
        var resumen = new LinkedHashMap<String, Map<String, BigDecimal>>();
        for (String concepto : List.of("SALDO_INICIAL", "EXTERNO_INGRESO", "EXTERNO_EGRESO",
                "PROVISION_CAJA_INGRESO", "PROVISION_CAJA_EGRESO", "REEMBOLSO_CAJA_INGRESO",
                "REEMBOLSO_CAJA_EGRESO", "TRASLADO_CHEQUE_INGRESO", "TRASLADO_CHEQUE_EGRESO", "SALDO_FINAL")) {
            resumen.put(concepto, new LinkedHashMap<>());
        }
        var porCaja = new ArrayList<Map<String, Object>>();
        var ids = new HashSet<Object>();
        for (var p : provisiones) {
            ids.add(p.get("idProvision"));
            var fila = new LinkedHashMap<>(p);
            fila.remove("idProvision");
            for (String medio : List.of("EFECTIVO", "CHEQUE")) {
                String prefijo = medio.equals("EFECTIVO") ? "efectivo" : "cheques";
                BigDecimal inicio = valor(p, prefijo + "Inicio");
                BigDecimal saldo = inicio;
                acumular(resumen, "SALDO_INICIAL", medio, inicio);
                for (var m : movimientos) {
                    if (!Objects.equals(p.get("idProvision"), m.get("idProvision")) || !medio.equals(m.get("medioPago"))) continue;
                    BigDecimal importe = valor(m, "valor");
                    String naturaleza = String.valueOf(m.get("naturaleza"));
                    if (!List.of("INGRESO", "EGRESO").contains(naturaleza)) throw new IllegalStateException("Naturaleza de caja no reconocida.");
                    saldo = naturaleza.equals("INGRESO") ? saldo.add(importe) : saldo.subtract(importe);
                }
                fila.put(prefijo + "Final", saldo);
                fila.put(prefijo + "Diferencia", "CERRADA".equals(p.get("estado"))
                    ? saldo.subtract(valor(p, prefijo + "Cierre")) : null);
                acumular(resumen, "SALDO_FINAL", medio, saldo);
            }
            porCaja.add(fila);
        }
        for (var m : movimientos) {
            if (!ids.contains(m.get("idProvision"))) throw new IllegalStateException("Existe un movimiento sin provisión correspondiente a la fecha.");
            String naturaleza = String.valueOf(m.get("naturaleza"));
            if (!List.of("INGRESO", "EGRESO").contains(naturaleza)) throw new IllegalStateException("Naturaleza de caja no reconocida.");
            String medio = String.valueOf(m.get("medioPago"));
            BigDecimal importe = valor(m, "valor");
            acumular(resumen, m.get("grupo") + "_" + naturaleza, medio, importe);
            m.put("ingresos", naturaleza.equals("INGRESO") ? importe : BigDecimal.ZERO);
            m.put("egresos", naturaleza.equals("EGRESO") ? importe : BigDecimal.ZERO);
            m.remove("idProvision");
        }
        var agencia = agencias().stream().filter(a -> filtro.idAgencia().equals(((Number) a.get("idAgencia")).intValue())).findFirst().orElseThrow();
        String nombreCaja = filtro.idCaja() == null ? "TODAS" : cajas.stream()
            .filter(c -> ((Number) c.get("idCaja")).longValue() == filtro.idCaja())
            .map(c -> c.get("codigoCaja") + " - " + c.get("nombreCaja")).findFirst().orElseThrow();
        return Map.of("agencia", agencia.get("codigoAgencia"), "fecha", filtro.fecha(), "caja", nombreCaja,
            "resumen", resumen, "cajas", porCaja, "movimientos", movimientos, "cantidadMovimientos", movimientos.size());
    }

    private BigDecimal valor(Map<String, Object> fila, String campo) {
        Object valor = fila.get(campo);
        return valor == null ? BigDecimal.ZERO : new BigDecimal(valor.toString());
    }

    private void acumular(Map<String, Map<String, BigDecimal>> resumen, String concepto, String medio, BigDecimal valor) {
        resumen.computeIfAbsent(concepto, k -> new LinkedHashMap<>()).merge(medio, valor, BigDecimal::add);
    }
}
