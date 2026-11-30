package co.assip.erp.cartera.informes.costas_judiciales.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraCostasJudicialesResponseDTO(LocalDate fecha, String modalidad, List<Map<String,Object>> detalle, List<Map<String,Object>> evolucion) {}
