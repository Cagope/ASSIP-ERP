package co.assip.erp.tesoreria.informes.operaciones_pendientes.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record OperacionesPendientesDetalleDTO(
    String codigoAgencia, String nombreAgencia, String moduloOrigen,
    String procesoOrigen, String naturaleza, LocalDate fechaDocumento,
    int diasAntiguedad, String rangoAntiguedad, String documento,
    String nombreTercero, String concepto, BigDecimal valorOriginal,
    BigDecimal valorEjecutado, BigDecimal saldoPendiente,
    BigDecimal porcentajeEjecucion, String estado, String usuarioRegistro,
    String funcionarioRegistro, LocalDateTime fechaCreacion, LocalDateTime fechaEdicion
) {}
