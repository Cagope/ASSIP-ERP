package co.assip.erp.oficial_cumplimiento.uiaf.transacciones.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Fila normalizada del informe UIAF Transacciones.
 * Los codigos regulatorios se asignan en el servicio, no en el DTO.
 * Los identificadores internos son para trazabilidad y no para exportacion.
 */
public record TransaccionUiafDTO(
        Long consecutivo,
        LocalDate fecha,
        String moneda,
        String oficina,
        String producto,
        String tipoTransaccion,
        BigDecimal valor,
        String medioPago,
        String cuenta,
        String documento,
        String digitoVerificacion,
        String tipoIdentificacion,
        String apellidos,
        String nombres,
        String razonSocial,
        String municipio,
        String actividadEconomica,
        BigDecimal ingresos,
        String tipoInforme,
        String caja,
        String documentoSoporte,
        String tipoMovimiento,
        Integer idAgencia,
        Integer idDatosPersonal,
        String moduloOrigen,
        String procesoOrigen,
        String referenciaOperacion
) {
}
