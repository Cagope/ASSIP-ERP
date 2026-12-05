package co.assip.erp.tesoreria.informes.operaciones_pendientes;

import co.assip.erp.tesoreria.informes.operaciones_pendientes.dto.*;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.*;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OperacionesPendientesInformeService {
    private final OperacionesPendientesInformeRepository repository;
    private static final List<String> RANGOS = List.of(
        "FECHA FUTURA", "DEL DIA", "1 A 3 DIAS", "4 A 7 DIAS",
        "8 A 15 DIAS", "16 A 30 DIAS", "MAS DE 30 DIAS"
    );

    public OperacionesPendientesInformeService(OperacionesPendientesInformeRepository repository) {
        this.repository = repository;
    }

    public List<Map<String, Object>> agencias(List<Integer> agencias) {
        return repository.agencias(agencias);
    }

    public List<Integer> seleccion(Integer agencia, List<Integer> autorizadas) {
        if (agencia == null || agencia == 0) {
            return autorizadas;
        }
        if (!autorizadas.contains(agencia)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        return List.of(agencia);
    }

    public Map<String, Object> filtros(List<Integer> agencias) {
        var filas = repository.consultar(agencias);
        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("agencias", repository.agencias(agencias));
        resultado.put("modulos", filas.stream().map(OperacionesPendientesDetalleDTO::moduloOrigen)
                .distinct().sorted().toList());
        resultado.put("procesos", filas.stream().map(r -> Map.of(
                "modulo", r.moduloOrigen(), "proceso", r.procesoOrigen())).distinct().toList());
        resultado.put("funcionarios", filas.stream().filter(r -> r.usuarioRegistro() != null)
                .map(r -> Map.of("usuario", r.usuarioRegistro(), "nombre",
                        Objects.toString(r.funcionarioRegistro(), r.usuarioRegistro()))).distinct().toList());
        resultado.put("rangos", RANGOS);
        return resultado;
    }

    public OperacionesPendientesInformeDTO consultar(OperacionesPendientesFiltrosDTO f,
            List<Integer> agencias) {
        validar(f.naturaleza(), List.of("ENTRADA", "SALIDA"));
        validar(f.estado(), List.of("PENDIENTE", "PARCIAL"));
        validar(f.antiguedad(), RANGOS);
        var filas = repository.consultar(agencias).stream()
                .filter(r -> coincide(f.modulo(), r.moduloOrigen()))
                .filter(r -> coincide(f.proceso(), r.procesoOrigen()))
                .filter(r -> coincide(f.naturaleza(), r.naturaleza()))
                .filter(r -> coincide(f.estado(), r.estado()))
                .filter(r -> coincide(f.antiguedad(), r.rangoAntiguedad()))
                .filter(r -> coincide(f.funcionario(), r.usuarioRegistro()))
                .filter(r -> todos(f.tercero()) || contiene(r.documento(), f.tercero())
                        || contiene(r.nombreTercero(), f.tercero()))
                .toList();
        var rangos = new LinkedHashMap<String, OperacionesPendientesResumenDTO>();
        for (String rango : RANGOS) {
            rangos.put(rango, resumen(filas.stream().filter(r -> rango.equals(r.rangoAntiguedad())).toList()));
        }
        return new OperacionesPendientesInformeDTO(LocalDate.now(), filas, resumen(filas),
                agrupar(filas, r -> r.codigoAgencia() + " - " + r.nombreAgencia()),
                agrupar(filas, OperacionesPendientesDetalleDTO::moduloOrigen),
                agrupar(filas, r -> r.moduloOrigen() + " / " + r.procesoOrigen()), rangos);
    }

    private void validar(String valor, List<String> opciones) {
        if (!todos(valor) && !opciones.contains(valor.trim().toUpperCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtro no válido");
        }
    }

    private boolean todos(String valor) {
        return valor == null || valor.isBlank() || "TODOS".equalsIgnoreCase(valor.trim())
                || "TODAS".equalsIgnoreCase(valor.trim());
    }

    private boolean coincide(String filtro, String valor) {
        return todos(filtro) || filtro.trim().equalsIgnoreCase(valor);
    }

    private boolean contiene(String valor, String filtro) {
        return valor != null && valor.toUpperCase(Locale.ROOT)
                .contains(filtro.trim().toUpperCase(Locale.ROOT));
    }

    private Map<String, OperacionesPendientesResumenDTO> agrupar(
            List<OperacionesPendientesDetalleDTO> filas,
            Function<OperacionesPendientesDetalleDTO, String> clave) {
        var grupos = filas.stream().collect(Collectors.groupingBy(clave, TreeMap::new, Collectors.toList()));
        Map<String, OperacionesPendientesResumenDTO> resultado = new LinkedHashMap<>();
        grupos.forEach((k, v) -> resultado.put(k, resumen(v)));
        return resultado;
    }

    private OperacionesPendientesResumenDTO resumen(List<OperacionesPendientesDetalleDTO> filas) {
        var entradas = filas.stream().filter(r -> "ENTRADA".equals(r.naturaleza())).toList();
        var salidas = filas.stream().filter(r -> "SALIDA".equals(r.naturaleza())).toList();
        BigDecimal e = sumar(entradas);
        BigDecimal s = sumar(salidas);
        // Las fechas futuras se muestran aparte y no cuentan como antigüedad negativa.
        var edades = filas.stream().filter(r -> r.diasAntiguedad() >= 0).toList();
        BigDecimal promedio = edades.isEmpty() ? BigDecimal.ZERO : BigDecimal.valueOf(
                edades.stream().mapToLong(OperacionesPendientesDetalleDTO::diasAntiguedad).sum())
                .divide(BigDecimal.valueOf(edades.size()), 1, RoundingMode.HALF_UP);
        return new OperacionesPendientesResumenDTO(filas.size(),
                filas.stream().filter(r -> "PENDIENTE".equals(r.estado())).count(),
                filas.stream().filter(r -> "PARCIAL".equals(r.estado())).count(),
                entradas.size(), salidas.size(), e, s, e.add(s), promedio,
                edades.stream().mapToInt(OperacionesPendientesDetalleDTO::diasAntiguedad).max().orElse(0));
    }

    private BigDecimal sumar(List<OperacionesPendientesDetalleDTO> filas) {
        return filas.stream().map(OperacionesPendientesDetalleDTO::saldoPendiente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
