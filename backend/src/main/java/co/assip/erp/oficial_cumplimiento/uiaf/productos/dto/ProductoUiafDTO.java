package co.assip.erp.oficial_cumplimiento.uiaf.productos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProductoUiafDTO(
        long csc,
        String producto,
        String tipoProducto,
        LocalDate fechaApertura,
        String municipio,
        String estado,
        BigDecimal valorEntradas,
        BigDecimal valorSalidas,
        BigDecimal valorSaldo,
        String documento,
        String nombre,
        String modulo,
        java.math.BigDecimal valorReal,
        String agencia,
        String estadoCuenta,
        Integer idDatosPersonal
) {}
