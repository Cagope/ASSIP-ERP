package co.assip.erp.cartera.informes.lineas;
import co.assip.erp.cartera.informes.lineas.dto.CarteraLineasResponseDTO;
import java.time.LocalDate;
import java.util.HashSet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraLineasService {
    private final CarteraLineasRepository repository;
    @Transactional(readOnly=true)
    public CarteraLineasResponseDTO consultar(String modalidad, LocalDate corte, Integer agencia, boolean consolidado, String clasificacion, String linea, String garantia) {
        boolean actual = "ACTUAL".equals(modalidad);
        if (!actual && !"CORTE".equals(modalidad)) throw new IllegalArgumentException("Modalidad inválida.");
        LocalDate fecha = actual ? LocalDate.now(java.time.ZoneId.of("America/Bogota")) : corte;
        if (fecha == null) throw new IllegalArgumentException("Seleccione un corte.");
        var filas = repository.detalle(fecha, agencia, consolidado, actual, clasificacion, linea, garantia);
        return new CarteraLineasResponseDTO(fecha, modalidad, filas);
    }
}
