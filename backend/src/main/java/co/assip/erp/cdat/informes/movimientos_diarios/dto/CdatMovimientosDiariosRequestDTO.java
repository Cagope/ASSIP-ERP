package co.assip.erp.cdat.informes.movimientos_diarios.dto;
import java.time.LocalDate;
public record CdatMovimientosDiariosRequestDTO(LocalDate desde, LocalDate hasta, Integer idAgencia, boolean comparar) {}
