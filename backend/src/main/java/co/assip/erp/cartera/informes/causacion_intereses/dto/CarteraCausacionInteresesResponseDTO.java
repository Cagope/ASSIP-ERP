package co.assip.erp.cartera.informes.causacion_intereses.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraCausacionInteresesResponseDTO(LocalDate desde, LocalDate hasta, List<Map<String,Object>> detalle) {}
