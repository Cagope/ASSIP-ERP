package co.assip.erp.cartera.gestion_cobro.llamadas;

import co.assip.erp.cartera.gestion_cobro.llamadas.dto.LlamadasRegistroDTO;

import co.assip.erp.cartera.gestion_cobro.llamadas.dto.LlamadasResponseDTO;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LlamadasService {
    private final LlamadasRepository repository;
    private final LlamadasCalculador calculador;

    @Transactional(readOnly = true)
    public LlamadasResponseDTO consultar(
            LocalDate corte, String buscar, List<Integer> agencias) {
        // Los saldos son actuales: no simular cortes históricos.
        if (!LocalDate.now().equals(corte)) {
            throw new IllegalArgumentException("Seleccione la fecha actual.");
        }
        String filtro = buscar == null ? "" : buscar.trim();
        var contactos = repository.codeudores(corte, filtro, agencias);
        List<Map<String, Object>> detalle = repository.detalle(corte, filtro, agencias).stream().map(fila -> {
            Map<String, Object> datos = new LinkedHashMap<>(fila);
            datos.put("codeudores", contactos.stream()
                    .filter(x -> fila.get("id_cartera_credito").equals(x.get("id_cartera_credito")))
                    .toList());
            calculador.completar(datos, corte);
            return datos;
        }).toList();
        return new LlamadasResponseDTO(corte, detalle);
    }

    @Transactional
    public Map<String, Object> guardar(LlamadasRegistroDTO d,
            List<Integer> agencias, int usuario) {
        LocalDate hoy = LocalDate.now();
        repository.bloquearCredito(d.credito(), agencias);
        var fila = consultar(hoy, repository.pagare(d.credito()), agencias)
                .detalle().stream()
                .filter(f -> ((Number) f.get("id_cartera_credito")).longValue() == d.credito())
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Crédito no disponible."));
        boolean titular = ((Number) fila.get("id_datos_personal")).longValue() == d.persona();
        if (!titular && !repository.codeudores(hoy, "gestion", agencias).stream()
                .anyMatch(c -> ((Number) c.get("id_cartera_credito")).longValue() == d.credito()
                        && ((Number) c.get("id_datos_personal")).longValue() == d.persona())) {
            throw new IllegalArgumentException("Contacto no autorizado para el crédito.");
        }
        var resultado = repository.resultados().stream()
                .filter(r -> ((Number) r.get("id_resultado_gestion_cobro")).longValue() == d.resultado())
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Resultado inválido."));
        if (d.telefono() == null || d.telefono().isBlank()
                || d.observaciones() == null || d.observaciones().isBlank()) {
            throw new IllegalArgumentException("Ingrese teléfono y observaciones.");
        }
        if (Boolean.TRUE.equals(resultado.get("contacto_efectivo"))
                && (d.nombre() == null || d.nombre().isBlank())) {
            throw new IllegalArgumentException("Ingrese la persona contactada.");
        }
        boolean compromiso = Boolean.TRUE.equals(resultado.get("requiere_compromiso"));
        boolean proximo = Boolean.TRUE.equals(resultado.get("requiere_proximo_contacto"));
        if (compromiso && (d.fechaCompromiso() == null || d.fechaCompromiso().isBefore(hoy)
                || d.valorCompromiso() == null || d.valorCompromiso().signum() <= 0)) {
            throw new IllegalArgumentException("Ingrese fecha y valor válido del compromiso.");
        }
        if (proximo && (d.proximoContacto() == null || d.proximoContacto().isBefore(hoy))) {
            throw new IllegalArgumentException("Ingrese fecha válida del próximo contacto.");
        }
        repository.insertarGestion(d, fila, titular, compromiso, proximo, usuario);
        return Map.of("pagare", fila.get("pagare"), "resultado", resultado.get("descripcion"));
    }

}
