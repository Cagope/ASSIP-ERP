package co.assip.erp.cartera.gestion_cobro.informes.cartera_abogados;

import java.util.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import co.assip.erp.cartera.gestion_cobro.informes.cartera_abogados.dto.*;

@Service
@RequiredArgsConstructor
public class CarteraAbogadosService {
    private final CarteraAbogadosRepository repository;

    public CarteraAbogadosResumenDTO consultar(CarteraAbogadosFiltroDTO f, List<Integer> agencias) {
        if (f.desde() == null || f.hasta() == null || f.desde().isAfter(f.hasta())) {
            throw new IllegalArgumentException("Rango de fechas inválido.");
        }
        var filas = repository.consultar(f, agencias);
        var detalle = filas.stream().map(this::limpiar).toList();
        return new CarteraAbogadosResumenDTO(resumen(filas),
                agrupar(filas, "control_abogado", "nombre_abogado"),
                agrupar(filas, "codigo_agencia", "nombre_agencia"), detalle, detalle, detalle);
    }

    private Map<String, Object> limpiar(Map<String, Object> fila) {
        var copia = new LinkedHashMap<>(fila);
        copia.remove("control_abogado");
        return copia;
    }

    private BigDecimal numero(Object valor) {
        return valor == null ? BigDecimal.ZERO : new BigDecimal(valor.toString());
    }

    private Map<String, Object> resumen(List<Map<String, Object>> filas) {
        var r = new LinkedHashMap<String, Object>();
        r.put("creditos_remitidos", filas.size());
        r.put("abogados_asignados", filas.stream().map(x -> x.get("control_abogado"))
                .filter(Objects::nonNull).distinct().count());
        r.put("creditos_activos", filas.stream().filter(x -> "A".equals(x.get("codigo_estado_cartera"))).count());
        r.put("creditos_sin_saldo_informado", filas.stream().filter(x -> x.get("saldo_actual") == null).count());
        for (String estado : List.of("NORMALIZADO", "SALDADO", "MEJORO", "MANTIENE MORA", "AUMENTO MORA", "NO ACTIVO", "SIN INFORMACION")) {
            r.put(estado.toLowerCase(Locale.ROOT).replace(' ', '_'),
                    filas.stream().filter(x -> estado.equals(x.get("estado_evolucion"))).count());
        }
        for (String campo : List.of("saldo_al_remitir", "saldo_actual", "variacion_saldo", "cantidad_pagos",
                "capital_recuperado", "intereses", "intereses_mora", "seguros", "aportes", "otros_conceptos",
                "total_recaudado", "diferencia_conciliacion")) {
            r.put(campo, filas.stream().map(x -> numero(x.get(campo))).reduce(BigDecimal.ZERO, BigDecimal::add));
        }
        BigDecimal base = numero(r.get("saldo_al_remitir"));
        r.put("porcentaje_recuperacion", base.signum() > 0
                ? numero(r.get("capital_recuperado")).multiply(BigDecimal.valueOf(100)).divide(base, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        return r;
    }

    private List<Map<String, Object>> agrupar(List<Map<String, Object>> filas, String clave, String etiqueta) {
        var grupos = new LinkedHashMap<Object, List<Map<String, Object>>>();
        for (var fila : filas) {
            grupos.computeIfAbsent(fila.get(clave), k -> new ArrayList<>()).add(fila);
        }
        var salida = new ArrayList<Map<String, Object>>();
        for (var grupo : grupos.values()) {
            var r = new LinkedHashMap<String, Object>();
            if (!clave.startsWith("control_")) {
                r.put(clave, grupo.get(0).get(clave));
            }
            r.put(etiqueta, grupo.get(0).get(etiqueta));
            r.putAll(resumen(grupo));
            salida.add(r);
        }
        return salida;
    }
}
