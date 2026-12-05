package co.assip.erp.contabilidad.dian.exogena.formato1001concepto5063.dto;

import java.math.BigDecimal;

public record Formato1001Concepto5063FilaDTO(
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
    String pais,
    BigDecimal valorIntereses,
    BigDecimal valorRetencion
) {}
