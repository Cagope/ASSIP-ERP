package co.assip.erp.cartera.informes.vencimientos;
import co.assip.erp.cartera.informes.vencimientos.dto.CarteraVencimientosResponseDTO;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraVencimientosService {
    private final CarteraVencimientosRepository repository;
    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public CarteraVencimientosResponseDTO consultar(LocalDate desde, LocalDate hasta, Integer agencia,
            boolean consolidado, String clasificacion, String linea, String garantia) {
        if (hasta.isBefore(desde)) throw new IllegalArgumentException("La fecha final debe ser igual o posterior a la inicial.");
        int ano = desde.getYear() - 1;
        var detalle = repository.detalle(desde, hasta, agencia, consolidado, clasificacion, linea, garantia);
        List<Map<String,Object>> referencia = List.of();
        return new CarteraVencimientosResponseDTO(desde, hasta, ano, detalle, referencia);
    }
}
