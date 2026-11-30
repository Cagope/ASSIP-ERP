package co.assip.erp.sarlaft.informes.personas_desactualizadas;

import co.assip.erp.sarlaft.informes.personas_desactualizadas.dto.InformePersonasDesactualizadasDTO;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class PersonasDesactualizadasService {
    private final PersonasDesactualizadasRepository repository;

    public PersonasDesactualizadasService(PersonasDesactualizadasRepository repository) {
        this.repository = repository;
    }

    public List<InformePersonasDesactualizadasDTO> consultar(Map<String, Object> filtros) {
        LocalDate corte = LocalDate.now();
        if (filtros != null && filtros.get("fechaCorte") != null
                && !filtros.get("fechaCorte").toString().isBlank()) {
            corte = LocalDate.parse(filtros.get("fechaCorte").toString());
        }
        if (corte.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de corte no puede ser futura.");
        }
        List<InformePersonasDesactualizadasDTO> registros = repository.consultar(corte);
        String estado = filtros == null ? "" : String.valueOf(filtros.getOrDefault("estado", ""));
        if ("ACTUALIZADO".equals(estado) || "DESACTUALIZADO".equals(estado)) {
            String seleccionado = estado;
            return registros.stream().filter(r -> seleccionado.equals(r.estado)).toList();
        }
        return registros;
    }
}
