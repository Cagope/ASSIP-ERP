package co.assip.erp.cartera.informes.causacion_seguros;
import co.assip.erp.cartera.informes.causacion_seguros.dto.CarteraCausacionSegurosResponseDTO;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraCausacionSegurosService {
    private final CarteraCausacionSegurosRepository repository;
    @Transactional(readOnly=true)
    public CarteraCausacionSegurosResponseDTO consultar(LocalDate desde, LocalDate hasta, Integer idAgencia, boolean consolidado, String tipo, String seguro, String clasificacion, String linea, String garantia, String zona, String subzona, String municipio) {
        if (desde.isAfter(hasta)) throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final.");
        if (!java.util.Set.of("", "HISTORICA", "MENSUAL", "EXTRAORDINARIA").contains(tipo)) throw new IllegalArgumentException("Tipo de causación inválido.");
        return new CarteraCausacionSegurosResponseDTO(desde,hasta,repository.detalle(desde, hasta, idAgencia, consolidado, tipo, seguro, clasificacion, linea, garantia, zona, subzona, municipio));
    }
}
