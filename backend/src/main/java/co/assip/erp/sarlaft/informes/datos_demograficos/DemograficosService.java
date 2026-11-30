package co.assip.erp.sarlaft.informes.demograficos;

import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

@Service
public class DemograficosService {
    private final DemograficosRepository repository;

    public DemograficosService(DemograficosRepository repository) {
        this.repository = repository;
    }

    public List<Map<String, Object>> consultar(Map<String, Object> filtros) {
        return repository.informeDatosDemograficos(filtros != null ? filtros : Map.of());
    }
}
