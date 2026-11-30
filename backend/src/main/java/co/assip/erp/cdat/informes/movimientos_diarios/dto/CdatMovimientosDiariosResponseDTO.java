package co.assip.erp.cdat.informes.movimientos_diarios.dto;
import java.util.*;
public record CdatMovimientosDiariosResponseDTO(CdatMovimientosDiariosRequestDTO solicitud, List<Map<String,Object>> actual, List<Map<String,Object>> anterior) {}
