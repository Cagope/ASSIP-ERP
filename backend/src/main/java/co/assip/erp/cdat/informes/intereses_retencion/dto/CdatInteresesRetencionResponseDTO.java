package co.assip.erp.cdat.informes.intereses_retencion.dto;
import java.util.*;
public record CdatInteresesRetencionResponseDTO(CdatInteresesRetencionRequestDTO solicitud, List<Map<String,Object>> actual, List<Map<String,Object>> anterior) {}
