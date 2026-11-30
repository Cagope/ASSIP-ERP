package co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor.dto;

import java.math.BigDecimal;
import java.util.List;

public record MovimientosNuevoAsesorResumenDTO(
        long totalMovimientosNuevoAsesor, long totalAsociados,
        BigDecimal totalDebitos, BigDecimal totalCreditos,
        List<MovimientoNuevoAsesorDTO> movimientos) {}
