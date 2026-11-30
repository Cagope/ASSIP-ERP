package co.assip.erp.cdat.informes.datos_basicos.dto;
import java.util.*;
public record CdatDatosBasicosResponseDTO(CdatDatosBasicosRequestDTO solicitud, List<Map<String,Object>> detalle, List<Map<String,Object>> historia) {}
