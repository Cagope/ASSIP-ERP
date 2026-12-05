package co.assip.erp.contabilidad.dian.exogena.formato1019v9.dto;

import java.math.BigDecimal;

public record Formato1019V9FilaDTO(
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
    String codigoCuenta,
    String tipoCuenta,
    String gmf,
    BigDecimal valorSaldo,
    BigDecimal promedioDiario,
    BigDecimal medianaDiaria,
    BigDecimal valorMaximo,
    BigDecimal valorMinimo,
    BigDecimal movimientosCreditos,
    long cantidadCreditos,
    BigDecimal promedioCreditos,
    BigDecimal medianaCreditos,
    BigDecimal movimientosDebitos,
    long cantidadDebitos,
    BigDecimal promedioDebitos
) {}
