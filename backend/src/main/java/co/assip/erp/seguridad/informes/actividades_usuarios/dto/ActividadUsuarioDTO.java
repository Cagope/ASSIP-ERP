package co.assip.erp.seguridad.informes.actividades_usuarios.dto;

import java.time.LocalDateTime;

public record ActividadUsuarioDTO(
        String fuente, Long idRegistro, Integer idUsuario, String usuario,
        LocalDateTime fechaHora, String modulo, String accion, String descripcion, String resultado, String ipOrigen
) {}
