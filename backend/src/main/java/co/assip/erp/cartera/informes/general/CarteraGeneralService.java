package co.assip.erp.cartera.informes.general;
import co.assip.erp.cartera.informes.general.dto.CarteraGeneralResponseDTO;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@Slf4j
@RequiredArgsConstructor
public class CarteraGeneralService {
    private final CarteraGeneralRepository repository;
    @Transactional(readOnly=true)
    public CarteraGeneralResponseDTO consultar(LocalDate corte,Integer agencia, boolean consolidado) {
        long inicio = System.nanoTime();
        var filas = repository.detalle(corte, agencia, consolidado);
        log.info("Cartera General: consulta JDBC={} ms, filas={}",
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicio), filas.size());
        long inicioValidacion = System.nanoTime();
        Set<Object> creditos=new HashSet<>();
        Set<Object> asociados=new HashSet<>();
        for(var fila:filas) {
            if(!creditos.add(fila.get("id_credito"))) throw new IllegalArgumentException("El corte contiene créditos duplicados. Revise la fotografía histórica.");
            asociados.add(fila.remove("asociado_interno"));
        }
        if(filas.isEmpty()) throw new IllegalArgumentException("No existen créditos activos con saldo para la agencia y corte definitivo seleccionados.");
        log.info("Cartera General: validacion de filas={} ms",
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicioValidacion));
        return new CarteraGeneralResponseDTO(filas, asociados.size());
    }
}
