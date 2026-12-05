package co.assip.erp.contabilidad.dian.formatos.formato1001;

import co.assip.erp.contabilidad.dian.formatos.formato1001.dto.Formato1001RequestDTO;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
@RequiredArgsConstructor
public class Formato1001Service {
    private final Formato1001Repository repository;

    public static final List<String> COLUMNAS = List.of("PAGO_DEDUCIBLE", "PAGO_NO_DEDUCIBLE",
            "IVA_DEDUCIBLE", "IVA_NO_DEDUCIBLE", "RETENCION_RENTA", "RETENCION_RENTA_ASUMIDA",
            "RETENCION_IVA_RESPONSABLES", "RETENCION_IVA_NO_RESIDENTES");

    public List<Map<String, Object>> agencias() {
        return repository.agencias().stream().filter(a -> SecurityUtils.getAgencias()
                .contains(((Number) a.get("id_agencia")).intValue())).toList();
    }

    public List<Map<String, Object>> conceptos(int ano) {
        return repository.conceptos(ano);
    }

    public record Resultado(String agencia, List<Map<String, Object>> filas,
            List<Map<String, Object>> soporte, List<Map<String, Object>> alertas,
            Map<String, BigDecimal> totales) {}

    private record Llave(String concepto, String tipo, String documento) {}

    @Transactional(readOnly = true)
    public Resultado consultar(Formato1001RequestDTO filtro) {
        return consultar(filtro, false);
    }

    @Transactional(readOnly = true)
    public Resultado consultar(Formato1001RequestDTO filtro, boolean soporteCompleto) {
        if (filtro == null || filtro.idAgencia() == null || filtro.anoGravable() == null
                || filtro.anoGravable() < 2000 || filtro.anoGravable() > 9998) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agencia y año válidos obligatorios");
        }
        var todas = repository.agencias();
        var autorizadas = agencias();
        var seleccion = autorizadas.stream().filter(a -> filtro.idAgencia() == 0
                || filtro.idAgencia().equals(((Number) a.get("id_agencia")).intValue())).toList();
        if (seleccion.isEmpty() || (filtro.idAgencia() == 0 && seleccion.size() != todas.size())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencias insuficientes para la consulta solicitada");
        }
        var ids = seleccion.stream().map(a -> ((Number) a.get("id_agencia")).intValue()).toList();
        String agencia = filtro.idAgencia() == 0 ? "00 - CONSOLIDADO" :
                texto(seleccion.get(0), "codigo_agencia") + " - " + texto(seleccion.get(0), "nombre_agencia");
        String concepto = Objects.toString(filtro.concepto(), "").trim();
        var conceptos = conceptos(filtro.anoGravable());
        if (conceptos.isEmpty() || (!concepto.isEmpty() && !concepto.equals("TODOS")
                && conceptos.stream().noneMatch(c -> concepto.equals(texto(c, "codigo_concepto"))))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Año o concepto sin configuración");
        }
        Map<Llave, Map<String, Object>> agrupado = new LinkedHashMap<>();
        List<Map<String, Object>> soporte = new ArrayList<>();
        List<Map<String, Object>> alertas = new ArrayList<>();
        for (var m : repository.movimientos(filtro.anoGravable(), ids)) {
            if (!concepto.isEmpty() && !concepto.equals("TODOS") && !concepto.equals(texto(m, "concepto"))) {
                continue;
            }
            soporte.add(m);
            if (Boolean.TRUE.equals(m.get("conflicto"))) {
                alerta(alertas, m, "CONFLICTO ENTRE CONCEPTOS");
                continue;
            }
            var llave = new Llave(texto(m, "concepto"), texto(m, "tipo_documento"), texto(m, "documento"));
            if (llave.tipo().isBlank() || llave.documento().isBlank()) {
                alerta(alertas, m, "IDENTIFICACION INCOMPLETA");
                continue;
            }
            var fila = agrupado.computeIfAbsent(llave, k -> identificar(m));
            String columna = texto(m, "columna");
            fila.put(columna, ((BigDecimal) fila.get(columna)).add((BigDecimal) m.get("valor")));
        }
        List<Map<String, Object>> filas = new ArrayList<>();
        Map<String, BigDecimal> totales = new LinkedHashMap<>();
        COLUMNAS.forEach(c -> totales.put(c, BigDecimal.ZERO));
        for (var fila : agrupado.values()) {
            if (COLUMNAS.stream().anyMatch(c -> ((BigDecimal) fila.get(c)).signum() < 0)) {
                alerta(alertas, fila, "VALOR NETO NEGATIVO");
            }
            if (COLUMNAS.stream().noneMatch(c -> ((BigDecimal) fila.get(c)).signum() > 0)) {
                continue;
            }
            for (String campo : List.of("direccion", "departamento", "ciudad", "pais")) {
                if (texto(fila, campo).isBlank()) alerta(alertas, fila, "FALTA " + campo.toUpperCase(Locale.ROOT));
            }
            if (texto(fila, "razon_social").isBlank() && (texto(fila, "primer_nombre").isBlank()
                    || texto(fila, "primer_apellido").isBlank())) {
                alerta(alertas, fila, "NOMBRE INCOMPLETO");
            }
            filas.add(fila);
            COLUMNAS.forEach(c -> totales.merge(c, (BigDecimal) fila.get(c), BigDecimal::add));
        }
        if (soporteCompleto) {
            Set<Llave> reportadas = new HashSet<>();
            for (var fila : filas) {
                reportadas.add(new Llave(texto(fila, "concepto"),
                        texto(fila, "tipo_documento"), texto(fila, "documento")));
            }
            soporte.clear();
            for (var m : repository.movimientos(filtro.anoGravable(), ids, true)) {
                if (!concepto.isEmpty() && !concepto.equals("TODOS")
                        && !concepto.equals(texto(m, "concepto"))) {
                    continue;
                }
                var detalle = new LinkedHashMap<String, Object>(m);
                var llave = new Llave(texto(m, "concepto"), texto(m, "tipo_documento"),
                        texto(m, "documento"));
                String motivo;
                if (texto(m, "tipo_comprobante").equals("CX")) {
                    motivo = "CIERRE ANUAL";
                } else if (!texto(m, "estado_movimiento").equals("C")) {
                    motivo = "ESTADO CONTABLE NO INCLUIDO";
                } else if (!Boolean.TRUE.equals(m.get("coincidencia"))) {
                    motivo = "SIN COINCIDENCIA CON CUENTA PRINCIPAL";
                } else if (((BigDecimal) m.get("valor")).signum() == 0) {
                    motivo = "OPERACION SIN VALOR";
                } else if (Boolean.TRUE.equals(m.get("conflicto"))) {
                    motivo = "CONFLICTO ENTRE CONCEPTOS";
                } else if (llave.tipo().isBlank() || llave.documento().isBlank()) {
                    motivo = "IDENTIFICACION INCOMPLETA";
                } else if (!reportadas.contains(llave)) {
                    motivo = "CONSOLIDADO SIN VALORES POSITIVOS";
                } else {
                    motivo = "INCLUIDO";
                }
                detalle.put("nombre_tercero", (texto(m, "primer_apellido") + " "
                        + texto(m, "segundo_apellido") + " " + texto(m, "nombres")).trim());
                detalle.put("resultado", motivo);
                detalle.put("valor_aplicado", motivo.equals("INCLUIDO")
                        ? m.get("valor") : BigDecimal.ZERO);
                soporte.add(detalle);
            }
        }
        return new Resultado(agencia, filas, soporte, alertas, totales);
    }

    private Map<String, Object> identificar(Map<String, Object> m) {
        Map<String, Object> f = new LinkedHashMap<>();
        for (String c : List.of("concepto", "tipo_documento", "documento", "direccion", "departamento", "ciudad", "pais")) {
            f.put(c, texto(m, c));
        }
        boolean natural = texto(m, "tipo_persona").equals("1");
        boolean juridica = texto(m, "tipo_persona").equals("2");
        String[] nombres = texto(m, "nombres").split("\\s+", 2);
        f.put("primer_apellido", natural ? texto(m, "primer_apellido") : "");
        f.put("segundo_apellido", natural ? texto(m, "segundo_apellido") : "");
        f.put("primer_nombre", natural ? nombres[0] : "");
        f.put("otros_nombres", natural && nombres.length > 1 ? nombres[1] : "");
        f.put("razon_social", juridica ? texto(m, "nombres") : "");
        COLUMNAS.forEach(c -> f.put(c, BigDecimal.ZERO));
        return f;
    }

    private void alerta(List<Map<String, Object>> alertas, Map<String, Object> dato, String motivo) {
        Map<String, Object> a = new LinkedHashMap<>(dato);
        a.put("motivo", motivo);
        alertas.add(a);
    }

    private String texto(Map<String, Object> dato, String campo) {
        return Objects.toString(dato.get(campo), "").trim();
    }
}
