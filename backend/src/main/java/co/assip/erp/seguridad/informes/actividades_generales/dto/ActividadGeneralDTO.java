package co.assip.erp.seguridad.informes.actividades_generales.dto;

import java.time.LocalDateTime;

public record ActividadGeneralDTO(
        String fuente, Long idRegistro, Integer idUsuario, String usuario,
        LocalDateTime fechaHora, String modulo, String accion, String descripcion, String resultado, String ipOrigen
) {}
