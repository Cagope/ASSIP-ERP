package co.assip.erp.sarlaft.asesores.movimientos.dto;

import java.math.BigDecimal;
import java.util.List;

public record MovimientosResumenDTO(
        long totalMovimientos, long totalAsociados,
        BigDecimal totalDebitos, BigDecimal totalCreditos,
        List<MovimientoAsesorDTO> movimientos) {}
