package co.assip.erp.cartera.gestion_cobro.informes.resultados_llamadas.dto;

import java.util.*;

public record ResultadosLlamadasResumenDTO(
    Map<String, Object> indicadores,
    List<Map<String, Object>> porResultado,
    List<Map<String, Object>> porFuncionario,
    List<Map<String, Object>> porAgencia,
    List<Map<String, Object>> detalle,
    List<Map<String, Object>> seguimiento,
    List<Map<String, Object>> compromisos) {}
