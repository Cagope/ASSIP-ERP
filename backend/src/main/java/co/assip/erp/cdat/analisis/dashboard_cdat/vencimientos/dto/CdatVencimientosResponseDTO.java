package co.assip.erp.cdat.analisis.dashboard_cdat.vencimientos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CdatVencimientosResponseDTO(String agencia, LocalDate fechaCorte, String fuente,
        int horizonteDias, Resumen resumen, List<Grupo> horizontes, List<Grupo> agencias,
        List<Grupo> mensual, List<Certificado> detalle) {
    public record Resumen(BigDecimal capitalTotal, BigDecimal capitalVencido,
            BigDecimal capital7Dias, BigDecimal capital30Dias, BigDecimal capital60Dias,
            BigDecimal capital90Dias, long cantidad, long depositantes, BigDecimal participacion,
            BigDecimal capitalHoy, BigDecimal capitalSinFecha) {}
    public record Grupo(String concepto, long cantidad, BigDecimal capital, BigDecimal participacion) {}
    public record Certificado(String codigoCdat, String agencia, Integer titular, String documento,
            String nombreCompleto, LocalDate fechaVencimiento, Long diasParaVencer, BigDecimal saldoActual) {}
}
