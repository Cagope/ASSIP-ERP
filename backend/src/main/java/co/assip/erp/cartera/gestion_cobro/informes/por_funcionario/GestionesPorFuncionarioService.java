package co.assip.erp.cartera.gestion_cobro.informes.por_funcionario;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import co.assip.erp.cartera.gestion_cobro.informes.por_funcionario.dto.*;

@Service
@RequiredArgsConstructor
public class GestionesPorFuncionarioService {
    private final GestionesPorFuncionarioRepository repository;

    public GestionesPorFuncionarioResumenDTO consultar(GestionesPorFuncionarioFiltroDTO f,
                                                     List<Integer> agencias) {
        if (f.desde() == null || f.hasta() == null || f.desde().isAfter(f.hasta())) {
            throw new IllegalArgumentException("Rango de fechas inválido.");
        }
        if (f.tipoDeudor() != null && !f.tipoDeudor().isBlank()
                && !Set.of("P", "C").contains(f.tipoDeudor())) {
            throw new IllegalArgumentException("Tipo de deudor inválido.");
        }
        var filas = repository.detalle(f, agencias);
        var indicadores = resumen(filas);
        var grupos = new TreeMap<String, List<Map<String, Object>>>();
        for (var fila : filas) {
            String clave = fila.get("control_usuario") + "/" + fila.get("codigo_agencia") + "/" + fila.get("codigo_gestion");
            grupos.computeIfAbsent(clave, k -> new ArrayList<>()).add(fila);
        }
        List<Map<String, Object>> parcial = new ArrayList<>();
        for (var grupo : grupos.values()) {
            var r = new LinkedHashMap<String, Object>();
            for (String k : List.of("usuario", "funcionario", "codigo_agencia", "nombre_agencia", "codigo_gestion", "tipo_gestion")) {
                r.put(k, grupo.get(0).get(k));
            }
            r.putAll(resumen(grupo));
            parcial.add(r);
        }
        // Los identificadores internos sirven únicamente para conteos distintos.
        List<Map<String, Object>> detalle = new ArrayList<>();
        for (var fila : filas) {
            var copia = new LinkedHashMap<>(fila);
            copia.keySet().removeIf(k -> k.startsWith("control_"));
            detalle.add(copia);
        }
        var porUsuario = new LinkedHashMap<Object, List<Map<String, Object>>>();
        for (var fila : filas) {
            porUsuario.computeIfAbsent(fila.get("control_usuario"), k -> new ArrayList<>()).add(fila);
        }
        List<Map<String, Object>> funcionarios = new ArrayList<>();
        for (var grupo : porUsuario.values()) {
            var r = new LinkedHashMap<String, Object>();
            r.put("usuario", grupo.get(0).get("usuario"));
            r.put("funcionario", grupo.get(0).get("funcionario"));
            r.putAll(resumen(grupo));
            funcionarios.add(r);
        }
        funcionarios.sort(Comparator.comparingLong((Map<String, Object> r) ->
                ((Number) r.get("total_gestiones")).longValue()).reversed());
        return new GestionesPorFuncionarioResumenDTO(indicadores, funcionarios, parcial, detalle);
    }

    private Map<String, Object> resumen(List<Map<String, Object>> filas) {
        var r = new LinkedHashMap<String, Object>();
        r.put("total_gestiones", filas.size());
        r.put("gestiones_titulares", filas.stream().filter(x -> "TITULAR".equals(x.get("tipo_deudor"))).count());
        r.put("gestiones_codeudores", filas.stream().filter(x -> "CODEUDOR".equals(x.get("tipo_deudor"))).count());
        r.put("creditos_gestionados", distintos(filas, "control_credito"));
        r.put("personas_gestionadas", distintos(filas, "control_persona"));
        r.put("usuarios_registradores", distintos(filas, "control_usuario"));
        r.put("agencias", distintos(filas, "codigo_agencia"));
        r.put("tipos_gestion", distintos(filas, "codigo_gestion"));
        r.put("contactos_efectivos", filas.stream().filter(x -> Boolean.TRUE.equals(x.get("contacto_efectivo"))).count());
        r.put("compromisos_pago", filas.stream().mapToLong(x -> ((Number) x.get("compromisos_pago")).longValue()).sum());
        r.put("valor_compromisos", filas.stream()
                .map(x -> new java.math.BigDecimal(x.get("valor_compromisos").toString()))
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        return r;
    }

    private long distintos(List<Map<String, Object>> filas, String campo) {
        return filas.stream().map(x -> x.get(campo)).filter(Objects::nonNull).distinct().count();
    }
}
