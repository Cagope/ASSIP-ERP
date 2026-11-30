package co.assip.erp.sarlaft.informes.movimientos_inusuales;

import co.assip.erp.sarlaft.informes.movimientos_inusuales.dto.InformeMovimientosInusualesDTO;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

@Service
public class MovimientosInusualesService {
    private final MovimientosInusualesRepository repository;

    public MovimientosInusualesService(MovimientosInusualesRepository repository) {
        this.repository = repository;
    }

    public List<InformeMovimientosInusualesDTO> consultar(Map<String, Object> filtros) {
        return repository.informeMovimientosInusuales(filtros != null ? filtros : Map.of());
    }
}
