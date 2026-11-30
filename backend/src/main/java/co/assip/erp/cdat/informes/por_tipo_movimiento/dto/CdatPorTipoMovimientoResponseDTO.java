package co.assip.erp.cdat.informes.por_tipo_movimiento.dto;
import java.util.*;
public record CdatPorTipoMovimientoResponseDTO(CdatPorTipoMovimientoRequestDTO solicitud, List<Map<String,Object>> actual, List<Map<String,Object>> anterior) {}
