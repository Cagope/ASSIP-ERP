package co.assip.erp.nomina.analisis.dashboard_nomina;

import co.assip.erp.nomina.analisis.dashboard_nomina.dto.DashboardNominaResponseDTO;
import co.assip.erp.nomina.analisis.dashboard_nomina.dto.DistribucionSalarialDTO;
import co.assip.erp.nomina.analisis.dashboard_nomina.dto.AlertasNominaDTO;
import co.assip.erp.nomina.analisis.dashboard_nomina.dto.DashboardNominaResponseDTO.Grupo;
import co.assip.erp.nomina.analisis.dashboard_nomina.DashboardNominaRepository.Fila;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardNominaService {
    private final DashboardNominaRepository repository;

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

    public DashboardNominaResponseDTO consultar(Integer agencia) {
        var ids = autorizadas(agencia);
        var filas = repository.consultar(ids);
        var activos = filas.stream().filter(Fila::activo).toList();
        var contratos = activos.stream().filter(f -> f.contrato() != null).toList();
        long empleados = contar(activos);
        long contratados = contar(contratos);
        BigDecimal salarios = sumar(contratos);
        BigDecimal promedio = contratados == 0 ? BigDecimal.ZERO :
                salarios.divide(BigDecimal.valueOf(contratados), 2, RoundingMode.HALF_UP);

        return new DashboardNominaResponseDTO(empleados,
                contar(filas.stream().filter(f -> !f.activo()).toList()),
                contratos.size(), empleados - contratados,
                repository.agencias(ids).size(), salarios, promedio,
                agrupar(activos, Fila::agencia, Fila::nombreAgencia, true),
                agrupar(contratos, Fila::seccion, Fila::seccion, false),
                agrupar(contratos, Fila::tipo, Fila::tipo, false),
                agrupar(contratos, f -> f.agencia() + "|" + f.seccion(), Fila::seccion, true));
    }

    private long contar(List<Fila> filas) {
        return filas.stream().map(Fila::empleado).distinct().count();
    }

    private BigDecimal sumar(List<Fila> filas) {
        return filas.stream().map(Fila::salario).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<Grupo> agrupar(List<Fila> filas, Function<Fila, String> clave,
            Function<Fila, String> nombre, boolean incluyeAgencia) {
        return filas.stream().collect(Collectors.groupingBy(clave, TreeMap::new,
                Collectors.toList())).values().stream().map(grupo -> {
            Fila primera = grupo.get(0);
            return new Grupo(incluyeAgencia ? primera.agencia() : null,
                    nombre.apply(primera), contar(grupo),
                    grupo.stream().filter(f -> f.contrato() != null).count(), sumar(grupo));
        }).toList();
    }
    public DistribucionSalarialDTO distribucionSalarial(Integer agencia) {
        var contratos = repository.consultar(autorizadas(agencia)).stream()
                .filter(f -> f.activo() && f.contrato() != null).toList();
        long empleados = contar(contratos);
        BigDecimal total = sumar(contratos);
        BigDecimal promedio = empleados == 0 ? BigDecimal.ZERO :
                total.divide(BigDecimal.valueOf(empleados), 2, RoundingMode.HALF_UP);
        BigDecimal minimo = contratos.stream().map(Fila::salario)
                .min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal maximo = contratos.stream().map(Fila::salario)
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal smmlv = repository.salarioMinimoVigente();
        var rangos = new java.util.ArrayList<Grupo>();
        if (smmlv != null && smmlv.signum() > 0) {
            String[] nombres = {"Hasta 1 SMMLV", ">1 a 2 SMMLV", ">2 a 3 SMMLV",
                    ">3 a 4 SMMLV", ">4 SMMLV"};
            for (int i = 0; i < nombres.length; i++) {
                final int indice = i;
                var grupo = contratos.stream().filter(f -> rango(f.salario(), smmlv) == indice)
                        .toList();
                rangos.add(new Grupo(null, nombres[i], contar(grupo), grupo.size(), sumar(grupo)));
            }
        }
        return new DistribucionSalarialDTO(empleados, contratos.size(), total, promedio,
                minimo, maximo, smmlv,
                agrupar(contratos, Fila::agencia, Fila::nombreAgencia, true),
                agrupar(contratos, Fila::seccion, Fila::seccion, false),
                agrupar(contratos, Fila::cargo, Fila::cargo, false), rangos);
    }

    private int rango(BigDecimal salario, BigDecimal smmlv) {
        for (int i = 1; i <= 4; i++) {
            if (salario.compareTo(smmlv.multiply(BigDecimal.valueOf(i))) <= 0) {
                return i - 1;
            }
        }
        return 4;
    }

    public AlertasNominaDTO alertas(Integer agencia) {
        var detalle = repository.alertas(autorizadas(agencia));
        var resumen = detalle.stream().collect(Collectors.groupingBy(
                AlertasNominaDTO.Alerta::codigo, TreeMap::new, Collectors.counting()));
        return new AlertasNominaDTO(detalle.size(), resumen, detalle);
    }
}
