package co.assip.erp.cdat.informes.nuevos_vencer.dto;
import java.time.LocalDate;
public record CdatNuevosVencerRequestDTO(Integer idAgencia, String tipo, LocalDate desde, LocalDate hasta, Boolean comparar, Boolean incluirVencidos) {}
