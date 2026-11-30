package co.assip.erp.sarlaft.informes.regla002;

import co.assip.erp.sarlaft.informes.regla002.dto.InformeRegla002DTO;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

@Service
public class Regla002Service {
    private final Regla002Repository repository;

    public Regla002Service(Regla002Repository repository) {
        this.repository = repository;
    }

    public List<InformeRegla002DTO> consultar(Map<String, Object> filtros) {
        return repository.informeRegla002(filtros != null ? filtros : Map.of());
    }
}
