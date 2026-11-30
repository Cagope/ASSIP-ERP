package co.assip.erp.cartera.informes.intereses_causados.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraInteresesCausadosInformeResponseDTO(LocalDate fecha, String modalidad, List<Map<String,Object>> detalle, List<Map<String,Object>> evolucion) {}
