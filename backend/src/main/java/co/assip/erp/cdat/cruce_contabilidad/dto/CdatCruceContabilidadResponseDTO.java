package co.assip.erp.cdat.cruce_contabilidad.dto;
import java.util.*;
public record CdatCruceContabilidadResponseDTO(CdatCruceContabilidadRequestDTO solicitud, List<Map<String,Object>> detalle, Map<String,Object> resumen) {}
