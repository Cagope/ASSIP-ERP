package co.assip.erp.cartera.gestion_cobro.informes.seguimiento_cartas.dto;

import java.util.*;

public record SeguimientoCartasResumenDTO(
    Map<String, Object> indicadores,
    List<Map<String, Object>> porTipo,
    List<Map<String, Object>> porFuncionario,
    List<Map<String, Object>> porAgencia,
    List<Map<String, Object>> detalle,
    List<Map<String, Object>> seguimiento,
    List<Map<String, Object>> evolucion) {}
