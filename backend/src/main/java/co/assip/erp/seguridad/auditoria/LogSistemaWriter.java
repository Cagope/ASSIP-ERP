package co.assip.erp.seguridad.auditoria;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Persiste el mismo modelo de datos en la tabla técnica independiente. */
@Service
@RequiredArgsConstructor
public class LogSistemaWriter {

    private final JdbcTemplate jdbcTemplate;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(LogEvento evento) {
        jdbcTemplate.update("""
                INSERT INTO seguridad.log_sistema (
                    id_usuario,
                    modulo,
                    accion,
                    descripcion,
                    fecha_evento,
                    ip_origen,
                    user_agent,
                    resultado
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                evento.getIdUsuario(),
                evento.getModulo(),
                evento.getAccion(),
                evento.getDescripcion(),
                evento.getFechaEvento(),
                evento.getIpOrigen(),
                evento.getUserAgent(),
                evento.getResultado()
        );
    }
}
