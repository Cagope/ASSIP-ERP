package co.assip.erp.cartera.informes.intereses_causados;
import co.assip.erp.cartera.informes.intereses_causados.dto.CarteraInteresesCausadosInformeResponseDTO;
import java.time.LocalDate;
import java.util.HashSet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraInteresesCausadosInformeService {
    private final CarteraInteresesCausadosInformeRepository repository;
    @Transactional(readOnly=true)
    public CarteraInteresesCausadosInformeResponseDTO consultar(String modalidad, LocalDate corte, Integer agencia, boolean consolidado, String clasificacion, String linea, String garantia, String zona, String subzona, String municipio, String estado, String saldo) {
        boolean actual = "ACTUAL".equals(modalidad);
        if (!actual && !"CORTE".equals(modalidad)) throw new IllegalArgumentException("Modalidad inválida.");
        LocalDate fecha = actual ? LocalDate.now(java.time.ZoneId.of("America/Bogota")) : corte;
        if (fecha == null) throw new IllegalArgumentException("Seleccione un corte.");
        if (!subzona.isBlank() && zona.isBlank()) throw new IllegalArgumentException("Seleccione la zona de la subzona.");
        if (!actual && repository.cortes().stream().noneMatch(c -> fecha.toString().equals(String.valueOf(c.get("fecha_corte"))))) throw new IllegalArgumentException("Seleccione un corte definitivo disponible.");
        var filas = repository.detalle(fecha, agencia, consolidado, actual, clasificacion, linea, garantia, zona, subzona, municipio).stream().filter(f -> estado.isBlank() || estado.equals(f.get("estado"))).filter(f -> {
            int signo = new java.math.BigDecimal(String.valueOf(f.get("saldo_intereses"))).signum();
            return saldo.isBlank() || ("POSITIVO".equals(saldo) && signo > 0) || ("CERO".equals(saldo) && signo == 0) || ("NEGATIVO".equals(saldo) && signo < 0);
        }).toList();
        return new CarteraInteresesCausadosInformeResponseDTO(fecha, modalidad, filas, repository.evolucion(fecha, agencia, consolidado, clasificacion, linea, garantia, zona, subzona, municipio));
    }
}
