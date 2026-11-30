package co.assip.erp.sarlaft.informes.titulares_desactualizados_cdat;

import co.assip.erp.sarlaft.informes.titulares_desactualizados_cdat.dto.InformeTitularesDesactualizadosCdatDTO;
import co.assip.erp.sarlaft.informes.titulares_desactualizados_cdat.dto.InformeTitularesDesactualizadosCdatDTO.Agencia;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TitularesDesactualizadosCdatService {
    private final TitularesDesactualizadosCdatRepository repository;

    public List<Agencia> agencias() {
        return repository.agencias(SecurityUtils.getAgencias());
    }

    public List<InformeTitularesDesactualizadosCdatDTO> consultar(Integer idAgencia, String estado, LocalDate fecha) {
        var ids = agencias().stream()
                .filter(a -> idAgencia == 0 || a.id().equals(idAgencia))
                .map(Agencia::id).toList();
        if (ids.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        if (!List.of("TODOS", "ACTUALIZADO", "DESACTUALIZADO", "SIN_FECHA", "FECHA_FUTURA").contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado no válido");
        }
        return repository.consultar(fecha, ids).stream()
                .filter(r -> "TODOS".equals(estado) || estado.equals(r.estado)).toList();
    }
}
