package co.assip.erp.cartera.informes.movimientos_alivios;
import co.assip.erp.cartera.informes.movimientos_alivios.dto.CarteraMovimientosAliviosResponseDTO;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraMovimientosAliviosService {
    private final CarteraMovimientosAliviosRepository repository;
    @Transactional(readOnly=true)
    public CarteraMovimientosAliviosResponseDTO consultar(LocalDate desde, LocalDate hasta, Integer idAgencia, boolean consolidado, String tipo, String estado, String clasificacion, String linea, String garantia, String zona, String subzona, String municipio) {
        if (desde.isAfter(hasta)) throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final.");
        if (!java.util.Set.of("", "CAUSACIÓN HISTÓRICA", "OTROS DÉBITOS HISTÓRICOS", "PAGO HISTÓRICO", "PAGO DE CUOTAS", "REVERSIÓN DE PAGOS", "MOVIMIENTOS SIN VALOR", "OTROS MOVIMIENTOS").contains(tipo)) throw new IllegalArgumentException("Tipo de movimiento inválido.");
        if (!java.util.Set.of("", "A", "N").contains(estado)) throw new IllegalArgumentException("Estado de movimiento inválido.");
        return new CarteraMovimientosAliviosResponseDTO(desde,hasta,repository.detalle(desde, hasta, idAgencia, consolidado, tipo, estado, clasificacion, linea, garantia, zona, subzona, municipio));
    }
}
