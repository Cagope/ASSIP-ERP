package co.assip.erp.contabilidad.dian.exogena.formato1026.dto;

import java.math.BigDecimal;

public record Formato1026FilaDTO(
    String codigoDian,
    String tipoDocumento,
    String documento,
    String dv,
    String primerApellido,
    String segundoApellido,
    String primerNombre,
    String segundoNombre,
    String razonSocial,
    String direccion,
    String departamento,
    String ciudad,
    BigDecimal valorSaldo
) {}
