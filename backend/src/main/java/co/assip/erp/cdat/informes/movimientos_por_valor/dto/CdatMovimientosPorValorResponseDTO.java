package co.assip.erp.cdat.informes.movimientos_por_valor.dto;
import java.util.*;
public record CdatMovimientosPorValorResponseDTO(CdatMovimientosPorValorRequestDTO solicitud, List<Map<String,Object>> actual, List<Map<String,Object>> anterior) {}
