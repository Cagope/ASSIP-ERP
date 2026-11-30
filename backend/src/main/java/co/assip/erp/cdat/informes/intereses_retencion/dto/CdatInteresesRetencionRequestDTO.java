package co.assip.erp.cdat.informes.intereses_retencion.dto;
import java.time.LocalDate;
public record CdatInteresesRetencionRequestDTO(LocalDate desde, LocalDate hasta, Integer idAgencia, boolean comparar) {}
