package co.assip.erp.seguridad.informes.resumen_actividades.dto;

import java.time.LocalDateTime;

public record DetalleActividadDTO(
        LocalDateTime fechaHora,
        String usuario,
        String modulo,
        String accion,
        String descripcion,
        String resultado,
        String ipOrigen) {
}
