package co.assip.erp.cartera.informes.edades_mora;
import co.assip.erp.cartera.informes.edades_mora.dto.CarteraEdadesMoraResponseDTO;
import java.time.LocalDate;
import java.util.HashSet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraEdadesMoraService {
    private final CarteraEdadesMoraRepository repository;
    @Transactional(readOnly=true)
    public CarteraEdadesMoraResponseDTO consultar(String modalidad, LocalDate corte, Integer agencia, boolean consolidado) {
        boolean actual = "ACTUAL".equals(modalidad);
        if (!actual && !"CORTE".equals(modalidad)) throw new IllegalArgumentException("Modalidad inválida.");
        LocalDate fecha = actual ? LocalDate.now(java.time.ZoneId.of("America/Bogota")) : corte;
        if (fecha == null) throw new IllegalArgumentException("Seleccione un corte.");
        var filas = repository.detalle(fecha, agencia, consolidado, actual);
        var ids = new HashSet<Object>();
        for (var fila : filas) {
            if (!ids.add(fila.get("id_credito"))) throw new IllegalArgumentException("Crédito duplicado: revise parametrización de mora o cierre.");
            if (actual && fila.get("edad_de_mora") == null) throw new IllegalArgumentException("Falta parametrización de mora para el crédito " + fila.get("pagare"));
        }
        return new CarteraEdadesMoraResponseDTO(fecha, modalidad, filas);
    }
}
