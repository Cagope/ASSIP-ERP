package co.assip.erp.depositos.informes.certificado_saldos.dto;

import java.math.BigDecimal;

public record CertificadoSaldosRendimientosDTO(
        BigDecimal revalorizacion, BigDecimal interesesAhorros,
        BigDecimal retencionAhorros, BigDecimal interesesCdatCausados,
        BigDecimal interesesCdatPagados, BigDecimal retencionCdat,
        BigDecimal interesesCartera) {}
