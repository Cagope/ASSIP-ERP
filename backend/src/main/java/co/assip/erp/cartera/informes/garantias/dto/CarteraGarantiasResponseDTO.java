package co.assip.erp.cartera.informes.garantias.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraGarantiasResponseDTO(LocalDate fecha, String modalidad, List<Map<String,Object>> detalle) {}
