package co.assip.erp.cartera.informes.obligaciones_codeudor;

import co.assip.erp.cartera.informes.obligaciones_codeudor.dto.CarteraObligacionesCodeudorResponseDTO;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CarteraObligacionesCodeudorService {
    private final CarteraObligacionesCodeudorRepository repository;

    @Transactional(readOnly = true)
    public CarteraObligacionesCodeudorResponseDTO consultar(Integer agencia, boolean consolidado,
            List<Integer> autorizadas, boolean accesoTotal, String estado, String clasificacion,
            String linea, String garantia, String zona, String subzona, String municipio,
            String documento, String propias, Integer cantidad) {
        if (!Set.of("A", "C", "K", "T").contains(estado)) {
            throw new IllegalArgumentException("Estado del crédito inválido.");
        }
        if (!Set.of("", "SI", "NO").contains(propias) || cantidad < 0) {
            throw new IllegalArgumentException("Filtro de obligaciones inválido.");
        }
        return new CarteraObligacionesCodeudorResponseDTO(repository.detalle(agencia, consolidado, autorizadas,
                accesoTotal, "T".equals(estado) ? "" : estado, clasificacion, linea,
                garantia, zona, subzona, municipio, documento.trim(), propias, cantidad));
    }
}
