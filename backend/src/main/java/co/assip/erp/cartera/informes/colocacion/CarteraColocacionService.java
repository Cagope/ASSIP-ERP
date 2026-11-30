package co.assip.erp.cartera.informes.colocacion;
import co.assip.erp.cartera.informes.colocacion.dto.CarteraColocacionResponseDTO;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraColocacionService {
    private final CarteraColocacionRepository repository;
    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public CarteraColocacionResponseDTO consultar(LocalDate desde, LocalDate hasta, Integer agencia,
            boolean consolidado, String clasificacion, String linea, String garantia) {
        if (hasta.isBefore(desde)) throw new IllegalArgumentException("La fecha final debe ser igual o posterior a la inicial.");
        if (desde.getYear() != hasta.getYear()) throw new IllegalArgumentException("Seleccione fechas del mismo año para comparar con el año anterior.");
        int ano = desde.getYear() - 1;
        var detalle = repository.detalle(desde, hasta, agencia, consolidado, clasificacion, linea, garantia);
        var referencia = repository.detalle(LocalDate.of(ano,1,1), LocalDate.of(ano,12,31), agencia, consolidado, clasificacion, linea, garantia);
        validar(detalle);
        validar(referencia);
        return new CarteraColocacionResponseDTO(desde, hasta, ano, detalle, referencia);
    }
    private void validar(List<Map<String,Object>> filas) {
        var ids = new HashSet<Object>();
        for (var fila : filas) {
            if (!ids.add(fila.get("id_credito"))) throw new IllegalArgumentException("Crédito duplicado: " + fila.get("pagare"));
        }
    }
}
