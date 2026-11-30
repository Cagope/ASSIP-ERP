package co.assip.erp.seguridad.auditoria;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Persistencia independiente del resultado HTTP, incluso ante rollback funcional. */
@Service
@RequiredArgsConstructor
public class LogEventoHttpWriter {

    private final LogEventoRepository repository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(LogEvento evento) {
        repository.saveAndFlush(evento);
    }
}
