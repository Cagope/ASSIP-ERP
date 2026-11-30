package co.assip.erp.cartera.informes.movimientos_seguros;
import co.assip.erp.cartera.informes.movimientos_seguros.dto.CarteraMovimientosSegurosResponseDTO;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraMovimientosSegurosService {
    private final CarteraMovimientosSegurosRepository repository;
    @Transactional(readOnly=true)
    public CarteraMovimientosSegurosResponseDTO consultar(LocalDate desde, LocalDate hasta, Integer idAgencia, boolean consolidado, String tipo, String estado, String seguro, String clasificacion, String linea, String garantia, String zona, String subzona, String municipio) {
        if (desde.isAfter(hasta)) throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final.");
        if (!java.util.Set.of("", "CAUSACION_HISTORICA", "CAUSACION_MENSUAL", "CAUSACION_EXTRAORDINARIA", "PAGO_HISTORICO", "PAGO_CUOTAS", "PAGO_CORRECCION", "REVERSION", "MANTENIMIENTO", "OTROS").contains(tipo)) throw new IllegalArgumentException("Tipo de movimiento inválido.");
        if (!java.util.Set.of("", "A", "N").contains(estado)) throw new IllegalArgumentException("Estado de movimiento inválido.");
        return new CarteraMovimientosSegurosResponseDTO(desde,hasta,repository.detalle(desde, hasta, idAgencia, consolidado, tipo, estado, seguro, clasificacion, linea, garantia, zona, subzona, municipio));
    }
}
