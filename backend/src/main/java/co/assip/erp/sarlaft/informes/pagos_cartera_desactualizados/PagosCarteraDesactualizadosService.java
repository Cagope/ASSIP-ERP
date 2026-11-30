package co.assip.erp.sarlaft.informes.pagos_cartera_desactualizados;

import co.assip.erp.sarlaft.informes.pagos_cartera_desactualizados.dto.InformePagosCarteraDesactualizadosDTO;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class PagosCarteraDesactualizadosService {
    private final PagosCarteraDesactualizadosRepository repository;

    public PagosCarteraDesactualizadosService(PagosCarteraDesactualizadosRepository repository) {
        this.repository = repository;
    }

    public List<InformePagosCarteraDesactualizadosDTO> consultar(LocalDate fechaInicial, LocalDate fechaFinal, Integer idAgencia) {
        if (fechaInicial == null || fechaFinal == null || fechaInicial.isAfter(fechaFinal)
                || fechaFinal.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Período de consulta inválido.");
        }
        List<Integer> agencias = SecurityUtils.getAgencias();
        if (idAgencia != null && idAgencia != 0) {
            if (!agencias.contains(idAgencia)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada.");
            }
            agencias = List.of(idAgencia);
        }
        return repository.consultar(fechaInicial, fechaFinal, agencias);
    }
}
