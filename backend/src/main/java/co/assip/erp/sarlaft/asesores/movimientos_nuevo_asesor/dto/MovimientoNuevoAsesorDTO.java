package co.assip.erp.sarlaft.asesores.movimientos_nuevo_asesor.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MovimientoNuevoAsesorDTO(
        String agencia, String tipo, String documento, String producto,
        String codigo, LocalDate fecha, String canal, String tipoMovimiento,
        BigDecimal valorDebitos, int numDebitos,
        BigDecimal valorCreditos, int numCreditos) {}
