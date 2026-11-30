package co.assip.erp.depositos.informes.certificado_saldos.dto;

import java.math.BigDecimal;

public record CertificadoSaldosItemDTO(
        String agencia, String codigoProducto, String producto,
        String numero, BigDecimal saldo) {}
