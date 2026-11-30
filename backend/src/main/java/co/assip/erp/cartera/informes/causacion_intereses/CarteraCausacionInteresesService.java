package co.assip.erp.cartera.informes.causacion_intereses;
import co.assip.erp.cartera.informes.causacion_intereses.dto.CarteraCausacionInteresesResponseDTO;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraCausacionInteresesService {
    private final CarteraCausacionInteresesRepository repository;
    @Transactional(readOnly=true)
    public CarteraCausacionInteresesResponseDTO consultar(LocalDate desde, LocalDate hasta, Integer idAgencia, boolean consolidado, String tipo, String clasificacion, String linea, String garantia, String zona, String subzona, String municipio) {
        if (desde.isAfter(hasta)) throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final.");
        if (!java.util.Set.of("", "MENSUAL").contains(tipo)) throw new IllegalArgumentException("Tipo de causación inválido.");
        return new CarteraCausacionInteresesResponseDTO(desde,hasta,repository.detalle(desde, hasta, idAgencia, consolidado, tipo, clasificacion, linea, garantia, zona, subzona, municipio));
    }
}
