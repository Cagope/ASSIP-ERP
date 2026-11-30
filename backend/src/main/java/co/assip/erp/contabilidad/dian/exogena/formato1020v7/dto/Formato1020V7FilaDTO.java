package co.assip.erp.contabilidad.dian.exogena.formato1020v7.dto;

import java.math.BigDecimal;

public record Formato1020V7FilaDTO(
    String tipoDocumento, String documento, String dv,
    String primerApellido, String segundoApellido,
    String primerNombre, String segundoNombre, String razonSocial,
    String direccion, String departamento, String ciudad, String pais,
    String numeroCdat, String tipo, String tipoMovimiento,
    BigDecimal saldoInicial, BigDecimal valorInversion,
    BigDecimal interesesCausados, BigDecimal interesesPagados,
    BigDecimal valorRetencion, BigDecimal saldoFinal
) {}
