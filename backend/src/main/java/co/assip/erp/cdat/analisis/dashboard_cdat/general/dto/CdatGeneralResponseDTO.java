package co.assip.erp.cdat.analisis.dashboard_cdat.general.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CdatGeneralResponseDTO(
        String agencia, LocalDate fechaCorte, String fuente, Resumen resumen,
        List<Grupo> agencias, List<Grupo> plazos, List<Grupo> tasas,
        List<Grupo> vencimientos, List<Punto> tendencia) {

    public record Resumen(long cantidad, long depositantes, BigDecimal capital,
            BigDecimal tasaNominalPonderada, BigDecimal plazoPromedio,
            BigDecimal valorPromedio) {}

    public record Grupo(String concepto, long cantidad, BigDecimal capital,
            BigDecimal tasaNominalPonderada, BigDecimal participacion) {}

    public record Punto(LocalDate fecha, String estado, Long cantidad, BigDecimal capital) {}
}
