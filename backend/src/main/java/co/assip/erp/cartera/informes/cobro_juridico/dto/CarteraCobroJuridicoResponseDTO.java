package co.assip.erp.cartera.informes.cobro_juridico.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraCobroJuridicoResponseDTO(LocalDate fecha, String modalidad, List<Map<String,Object>> detalle, List<Map<String,Object>> evolucion) {}
