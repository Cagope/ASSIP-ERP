package co.assip.erp.sarlaft.informes.cancelaciones_cdat_desactualizados;

import co.assip.erp.sarlaft.informes.cancelaciones_cdat_desactualizados.dto.InformeCancelacionesCdatDesactualizadosDTO;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class CancelacionesCdatDesactualizadosService {
    private final CancelacionesCdatDesactualizadosRepository repository;

    public CancelacionesCdatDesactualizadosService(CancelacionesCdatDesactualizadosRepository repository) {
        this.repository = repository;
    }

    public List<InformeCancelacionesCdatDesactualizadosDTO.Agencia> agencias() {
        return repository.agencias(SecurityUtils.getAgencias());
    }

    public List<InformeCancelacionesCdatDesactualizadosDTO> consultar(LocalDate fechaInicial, LocalDate fechaFinal, Integer idAgencia) {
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
