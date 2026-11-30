package co.assip.erp.sarlaft.informes.regla003;

import co.assip.erp.sarlaft.informes.regla003.dto.InformeRegla003DTO;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class Regla003Service {

    private final Regla003Repository repository;

    public Regla003Service(Regla003Repository repository) {
        this.repository = repository;
    }

    public List<InformeRegla003DTO> consultar(Map<String, Object> filtros) {
        LocalDate fechaCorte = LocalDate.now();

        if (filtros != null && filtros.get("fechaCorte") != null) {
            String valor = filtros.get("fechaCorte").toString().trim();
            if (!valor.isEmpty()) {
                fechaCorte = LocalDate.parse(valor);
            }
        }

        if (fechaCorte.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de corte no puede ser futura.");
        }

        return repository.informeRegla003(fechaCorte);
    }
}
