package co.assip.erp.sarlaft.informes.fechas_actualizacion_asociados.dto;

import java.time.LocalDate;
import java.util.List;

public record InformeFechasActualizacionAsociadosDTO(
        LocalDate fechaCorte, LocalDate fechaConsulta, int idAgencia,
        Resumen resumen, List<Detalle> detalle) {
    public record Solicitud(Integer idAgencia, Integer ano, Integer mes) {}
    public record Agencia(Integer id, String codigo, String nombre) {}
    public record Detalle(String agencia, String documento, String nombre,
                          LocalDate fechaActualizacion) {}
    public record Resumen(long totalAsociados, long actualizados,
                          long desactualizados, long sinFecha, long fechaFutura) {}
}
