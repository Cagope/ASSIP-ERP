package co.assip.erp.cdat.informes.por_tipo_movimiento.dto;
import java.time.LocalDate;
public record CdatPorTipoMovimientoRequestDTO(LocalDate desde, LocalDate hasta, Integer idAgencia, boolean comparar, String tipoMovimiento) {}
