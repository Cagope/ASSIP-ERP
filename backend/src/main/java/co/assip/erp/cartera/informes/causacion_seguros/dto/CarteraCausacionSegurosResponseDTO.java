package co.assip.erp.cartera.informes.causacion_seguros.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraCausacionSegurosResponseDTO(LocalDate desde, LocalDate hasta, List<Map<String,Object>> detalle) {}
