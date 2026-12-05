package co.assip.erp.cajas.informes.departamento;

import co.assip.erp.cajas.informes.departamento.dto.InformeDepartamentoRequestDTO;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

@Service
@RequiredArgsConstructor
public class InformeDepartamentoService {
    private final InformeDepartamentoRepository repository;
    private final UsuarioSesionService sesion;

    public List<Map<String, Object>> agencias() {
        sesion.idUsuario();
        return repository.agencias().stream()
            .filter(a -> sesion.perteneceA(((Number) a.get("idAgencia")).intValue()))
            .toList();
    }

    public List<Map<String, Object>> cajas(Integer agencia) {
        sesion.validarAgencia(agencia);
        return repository.cajas(agencia);
    }

    public List<Map<String, Object>> departamentos(Integer agencia) {
        sesion.validarAgencia(agencia);
        return repository.departamentos(agencia);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Map<String, Object> consultar(InformeDepartamentoRequestDTO filtro) {
        if (filtro == null || filtro.idAgencia() == null || filtro.fecha() == null) {
            throw new IllegalArgumentException("Seleccione agencia y fecha.");
        }
        sesion.validarAgencia(filtro.idAgencia());
        String caja = filtro.idCaja() == null ? "TODAS" : cajas(filtro.idAgencia()).stream()
            .filter(c -> ((Number) c.get("idCaja")).longValue() == filtro.idCaja())
            .map(c -> c.get("codigoCaja") + " - " + c.get("nombreCaja"))
            .findFirst().orElseThrow(() -> new IllegalArgumentException("La caja no pertenece a la agencia."));
        String clave = filtro.departamento();
        boolean todos = clave == null || clave.isBlank() || "TODOS".equals(clave);
        String departamento = todos ? "TODOS" : departamentos(filtro.idAgencia()).stream()
            .filter(d -> clave.equals(d.get("clave")))
            .map(d -> (d.get("codigo") + " " + d.get("nombre")).trim())
            .findFirst().orElseThrow(() -> new IllegalArgumentException("Departamento no válido."));

        var movimientos = repository.movimientos(filtro.idAgencia(), filtro.fecha(), filtro.idCaja())
            .stream().filter(m -> todos || clave.equals(m.get("clave"))).toList();
        var resumen = new LinkedHashMap<String, Map<String, Object>>();
        var totales = nuevaFila("", "TOTAL GENERAL");
        for (var m : movimientos) {
            String naturaleza = String.valueOf(m.get("naturaleza"));
            if (!List.of("INGRESO", "EGRESO").contains(naturaleza)) {
                throw new IllegalStateException("Naturaleza de caja no reconocida.");
            }
            BigDecimal valor = new BigDecimal(m.get("valor").toString());
            boolean ingreso = "INGRESO".equals(naturaleza);
            m.put("ingresos", ingreso ? valor : BigDecimal.ZERO);
            m.put("egresos", ingreso ? BigDecimal.ZERO : valor);
            String medio = String.valueOf(m.get("medioPago"));
            String campo = (ingreso ? "ingresos" : "egresos") + switch (medio) {
                case "EFECTIVO" -> "Efectivo";
                case "CHEQUE" -> "Cheques";
                default -> "Otros";
            };
            var fila = resumen.computeIfAbsent(m.get("clave") + "|" + m.get("departamento"),
                k -> nuevaFila(String.valueOf(m.get("codigo")), String.valueOf(m.get("departamento"))));
            acumular(fila, campo, valor);
            acumular(totales, campo, valor);
        }
        var agencia = agencias().stream()
            .filter(a -> filtro.idAgencia().equals(((Number) a.get("idAgencia")).intValue()))
            .findFirst().orElseThrow();
        return Map.of("agencia", agencia.get("codigoAgencia"), "fecha", filtro.fecha(),
            "caja", caja, "departamento", departamento, "resumen", new ArrayList<>(resumen.values()),
            "totales", totales, "movimientos", movimientos, "cantidadMovimientos", movimientos.size());
    }

    private Map<String, Object> nuevaFila(String codigo, String nombre) {
        var fila = new LinkedHashMap<String, Object>();
        fila.put("codigo", codigo);
        fila.put("departamento", nombre);
        for (String campo : List.of("ingresosEfectivo", "ingresosCheques", "ingresosOtros",
                "egresosEfectivo", "egresosCheques", "egresosOtros")) {
            fila.put(campo, BigDecimal.ZERO);
        }
        fila.put("cantidadMovimientos", 0);
        return fila;
    }

    private void acumular(Map<String, Object> fila, String campo, BigDecimal valor) {
        fila.put(campo, ((BigDecimal) fila.get(campo)).add(valor));
        fila.put("cantidadMovimientos", ((Integer) fila.get("cantidadMovimientos")) + 1);
    }
}
