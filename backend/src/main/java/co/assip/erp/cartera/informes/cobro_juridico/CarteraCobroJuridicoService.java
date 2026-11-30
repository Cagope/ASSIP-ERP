package co.assip.erp.cartera.informes.cobro_juridico;
import co.assip.erp.cartera.informes.cobro_juridico.dto.CarteraCobroJuridicoResponseDTO;
import java.time.LocalDate;
import java.util.HashSet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraCobroJuridicoService {
    private final CarteraCobroJuridicoRepository repository;
    @Transactional(readOnly=true)
    public CarteraCobroJuridicoResponseDTO consultar(String modalidad, LocalDate corte, Integer agencia, boolean consolidado, String clasificacion, String linea, String garantia, String zona, String subzona, String municipio, String estado, String juridico, String edad, String documento) {
        boolean actual = "ACTUAL".equals(modalidad);
        if (!actual && !"CORTE".equals(modalidad)) throw new IllegalArgumentException("Modalidad inválida.");
        LocalDate fecha = actual ? LocalDate.now(java.time.ZoneId.of("America/Bogota")) : corte;
        if (fecha == null) throw new IllegalArgumentException("Seleccione un corte.");
        if (!subzona.isBlank() && zona.isBlank()) throw new IllegalArgumentException("Seleccione la zona de la subzona.");
        if (!actual && repository.cortes().stream().noneMatch(c -> fecha.toString().equals(String.valueOf(c.get("fecha_corte"))))) throw new IllegalArgumentException("Seleccione un corte definitivo disponible.");
        var filas = repository.detalle(fecha, agencia, consolidado, actual, clasificacion, linea, garantia, zona, subzona, municipio, estado, juridico, edad, documento);
        return new CarteraCobroJuridicoResponseDTO(fecha, modalidad, filas, actual ? java.util.List.of() : repository.evolucion(fecha, agencia, consolidado, clasificacion, linea, garantia, zona, subzona, municipio, estado, juridico, edad, documento));
    }
}
