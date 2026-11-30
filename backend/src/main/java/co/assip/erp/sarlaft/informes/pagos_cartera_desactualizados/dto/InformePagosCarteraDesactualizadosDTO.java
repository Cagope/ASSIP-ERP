package co.assip.erp.sarlaft.informes.pagos_cartera_desactualizados.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InformePagosCarteraDesactualizadosDTO(
    Long idExtractoCartera, String codigoAgencia, String documento,
    String nombreCompleto, String nombreLineaCredito, String pagare,
    LocalDate fechaPago, String tipoComprobante, String numeroComprobante,
    String formaPago, BigDecimal valorPago, LocalDate fechaActualizacion,
    Integer diasDesactualizado
) {}
