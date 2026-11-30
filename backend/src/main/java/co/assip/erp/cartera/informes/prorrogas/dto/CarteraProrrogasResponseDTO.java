package co.assip.erp.cartera.informes.prorrogas.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraProrrogasResponseDTO(LocalDate fecha, String modalidad, List<Map<String,Object>> detalle, List<Map<String,Object>> prorrogas, List<Map<String,Object>> universo) {}
