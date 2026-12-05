package co.assip.erp.contabilidad.dian.herramientas.auxiliarresumido.dto;

import java.math.BigDecimal;

public record AuxiliarResumidoTotalesDTO(
        long registros,
        long cuentas,
        long terceros,
        long movimientos,
        BigDecimal totalDebitos,
        BigDecimal totalCreditos,
        BigDecimal diferencia,
        long registrosNetoCero
) {}
