package co.assip.erp.cartera.informes.garantias;
import co.assip.erp.cartera.informes.garantias.dto.CarteraGarantiasResponseDTO;
import java.time.LocalDate;
import java.util.HashSet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraGarantiasService {
    private final CarteraGarantiasRepository repository;
    @Transactional(readOnly=true)
    public CarteraGarantiasResponseDTO consultar(String modalidad, LocalDate corte, Integer agencia, boolean consolidado, String clasificacion, String linea, String garantia, String codigoGarantia, String subgarantia) {
        boolean actual = "ACTUAL".equals(modalidad);
        if (!actual && !"CORTE".equals(modalidad)) throw new IllegalArgumentException("Modalidad inválida.");
        LocalDate fecha = actual ? LocalDate.now(java.time.ZoneId.of("America/Bogota")) : corte;
        if (fecha == null) throw new IllegalArgumentException("Seleccione un corte.");
        var filas = repository.detalle(fecha, agencia, consolidado, actual, clasificacion, linea, garantia, codigoGarantia, subgarantia);
        return new CarteraGarantiasResponseDTO(fecha, modalidad, filas);
    }
}
