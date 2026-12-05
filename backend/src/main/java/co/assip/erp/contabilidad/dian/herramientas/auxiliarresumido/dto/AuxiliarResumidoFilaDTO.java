package co.assip.erp.contabilidad.dian.herramientas.auxiliarresumido.dto;

import java.math.BigDecimal;

public record AuxiliarResumidoFilaDTO(
        String cuenta,
        String nombreCuenta,
        String naturaleza,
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
        BigDecimal totalDebitos,
        BigDecimal totalCreditos,
        BigDecimal movimientoNeto,
        long cantidadMovimientos,
        String agencia,
        String fecha,
        String tipoComprobante,
        String numeroComprobante,
        String detalleMovimiento
) {}
