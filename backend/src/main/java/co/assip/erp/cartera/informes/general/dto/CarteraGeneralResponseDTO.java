package co.assip.erp.cartera.informes.general.dto;
import java.util.List;
import java.util.Map;
public record CarteraGeneralResponseDTO(List<Map<String,Object>> detalle, int asociados) {}
