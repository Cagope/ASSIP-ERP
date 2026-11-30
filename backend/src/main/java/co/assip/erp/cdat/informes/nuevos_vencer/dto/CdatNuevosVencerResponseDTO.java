package co.assip.erp.cdat.informes.nuevos_vencer.dto;
import java.util.*;
public record CdatNuevosVencerResponseDTO(CdatNuevosVencerRequestDTO solicitud, List<Map<String,Object>> detalle, Map<String,Object> resumen, List<Map<String,Object>> anterior, Map<String,Object> resumenAnterior, String avisoComparativo) {}
