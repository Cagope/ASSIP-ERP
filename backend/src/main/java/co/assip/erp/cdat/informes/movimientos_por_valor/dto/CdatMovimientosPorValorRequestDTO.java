package co.assip.erp.cdat.informes.movimientos_por_valor.dto;
import java.time.LocalDate;
public record CdatMovimientosPorValorRequestDTO(LocalDate desde, LocalDate hasta, Integer idAgencia, java.math.BigDecimal valor) {}
