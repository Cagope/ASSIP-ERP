package co.assip.erp.tesoreria.informes.cheques_caja.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ChequesCajaItemDTO(
    String codigoAgencia,
    String agencia,
    String codigoCaja,
    String caja,
    String tipoCaja,
    Integer codigoBanco,
    String banco,
    String cheque,
    LocalDate fechaRecibido,
    Integer dias,
    BigDecimal valor,
    String estado,
    LocalDate fechaEstado,
    String modulo,
    String proceso,
    String referencia,
    String documento,
    String titular,
    String forma,
    String soporte,
    String tipoComprobante,
    String comprobante,
    String concepto,
    LocalDate fechaConsignacion,
    String numeroConsignacion,
    LocalDate fechaConfirmacion,
    String observacion
) {}
