package co.assip.erp.sarlaft.informes.cancelaciones_cdat_desactualizados.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InformeCancelacionesCdatDesactualizadosDTO(
    Long idDatosPersonal, String codigoAgencia, String documento,
    String nombreCompleto, String codigoCdat, LocalDate fechaApertura,
    LocalDate fechaCancelacion, String modalidadCdat, BigDecimal capitalOriginal,
    LocalDate fechaActualizacion, Integer diasDesactualizado
) {
    public record Agencia(Integer id, String codigo, String nombre) {}
}
