package co.assip.erp.sarlaft.asesores.movimientos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MovimientoAsesorDTO(
        String agencia, String tipo, String documento, String producto,
        String codigo, LocalDate fecha, String canal, String tipoMovimiento,
        BigDecimal valorDebitos, int numDebitos,
        BigDecimal valorCreditos, int numCreditos) {}
