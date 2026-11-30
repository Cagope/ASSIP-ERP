package co.assip.erp.seguridad.auditoria;

import co.assip.erp.general.agencia.Agencia;
import co.assip.erp.general.agencia.AgenciaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Resuelve identificadores internos a referencias legibles para auditoría. */
@Service
@RequiredArgsConstructor
public class AuditoriaDescripcionService {

    private final AgenciaRepository agenciaRepository;

    /** Conserva el identificador técnico y añade código y nombre institucional. */
    public String agencia(Integer idAgencia) {
        if (idAgencia == null) {
            return "agencia no informada";
        }
        return agenciaRepository.findById(idAgencia)
                .map(this::describirAgencia)
                .orElse("agencia id=" + idAgencia + " (sin correspondencia)");
    }

    private String describirAgencia(Agencia agencia) {
        return "agencia " + agencia.getCodigoAgencia()
                + " - " + agencia.getNombreAgencia()
                + " (id=" + agencia.getIdAgencia() + ")";
    }
}
