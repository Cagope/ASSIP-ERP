package co.assip.erp.nomina.informes.planta_personal;

import co.assip.erp.nomina.informes.planta_personal.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlantaPersonalService {
    private final PlantaPersonalRepository repository;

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

    public Map<String, Object> filtros() {
        return repository.filtros(autorizadas(null));
    }

    public PlantaPersonalInformeDTO consultar(PlantaPersonalFiltrosDTO filtros) {
        String estado = filtros.estado() == null ? "ACTIVOS" : filtros.estado();
        if (!List.of("ACTIVOS", "INACTIVOS", "TODOS").contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado no válido.");
        }
        var ids = autorizadas(filtros.idAgencia());
        var filas = repository.consultar(ids, filtros, estado, LocalDate.now());
        // Los indicadores salariales corresponden exclusivamente a contratos activos.
        var activos = filas.stream().filter(f -> "ACTIVO".equals(f.estado())).toList();
        long empleados = activos.stream().map(PlantaPersonalFilaDTO::idEmpleado).distinct().count();
        BigDecimal salarios = activos.stream().map(PlantaPersonalFilaDTO::salarioBase)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        long administrativos = contarSeccion(activos, "Administrativo");
        long operativos = contarSeccion(activos, "Operativo");
        var porAgencia = activos.stream().collect(Collectors.groupingBy(
                PlantaPersonalFilaDTO::agencia, TreeMap::new,
                Collectors.mapping(PlantaPersonalFilaDTO::idEmpleado,
                        Collectors.collectingAndThen(Collectors.toSet(), s -> (long) s.size()))));
        var porTipo = activos.stream().collect(Collectors.groupingBy(
                f -> Objects.toString(f.tipoContrato(), "Sin tipo"), TreeMap::new, Collectors.counting()));
        return new PlantaPersonalInformeDTO(estado, repository.agencias(ids), filas,
                empleados, activos.size(), salarios, administrativos, operativos, porAgencia, porTipo);
    }

    private long contarSeccion(List<PlantaPersonalFilaDTO> filas, String seccion) {
        return filas.stream().filter(f -> seccion.equalsIgnoreCase(f.seccion()))
                .map(PlantaPersonalFilaDTO::idEmpleado).distinct().count();
    }
}
