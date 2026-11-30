package co.assip.erp.seguridad.informes.resumen_actividades.dto;

public record ResumenActividadDTO(
        Integer idUsuario,
        String usuario,
        String modulo,
        String accion,
        long cantidad) {
}
