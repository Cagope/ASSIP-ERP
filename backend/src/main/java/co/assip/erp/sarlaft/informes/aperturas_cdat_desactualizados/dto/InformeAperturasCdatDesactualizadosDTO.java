package co.assip.erp.sarlaft.informes.aperturas_cdat_desactualizados.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InformeAperturasCdatDesactualizadosDTO(
    Long idDatosPersonal, String codigoAgencia, String documento,
    String nombreCompleto, String codigoCdat, LocalDate fechaApertura,
    String modalidadCdat, BigDecimal valorApertura,
    LocalDate fechaActualizacion, Integer diasDesactualizado
) {
    public record Agencia(Integer id, String codigo, String nombre) {}
}
