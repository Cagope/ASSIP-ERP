package co.assip.erp.cartera.informes.zonas;
import co.assip.erp.cartera.informes.zonas.dto.CarteraZonasResponseDTO;
import java.time.LocalDate;
import java.util.HashSet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraZonasService {
    private final CarteraZonasRepository repository;
    @Transactional(readOnly=true)
    public CarteraZonasResponseDTO consultar(String modalidad, LocalDate corte, Integer agencia, boolean consolidado, String clasificacion, String linea, String garantia, String zona, String subzona, String municipio) {
        boolean actual = "ACTUAL".equals(modalidad);
        if (!actual && !"CORTE".equals(modalidad)) throw new IllegalArgumentException("Modalidad inválida.");
        LocalDate fecha = actual ? LocalDate.now(java.time.ZoneId.of("America/Bogota")) : corte;
        if (fecha == null) throw new IllegalArgumentException("Seleccione un corte.");
        if (!subzona.isBlank() && zona.isBlank()) throw new IllegalArgumentException("Seleccione la zona de la subzona.");
        var filas = repository.detalle(fecha, agencia, consolidado, actual, clasificacion, linea, garantia, zona, subzona, municipio);
        return new CarteraZonasResponseDTO(fecha, modalidad, filas);
    }
}
