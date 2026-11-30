package co.assip.erp.cdat.informes.causacion_mensual_intereses.dto;
import java.util.*;
public record CdatCausacionMensualInteresesResponseDTO(CdatCausacionMensualInteresesRequestDTO solicitud, List<Map<String,Object>> detalle) {}
