package co.assip.erp.tesoreria.informes.limites_efectivo.dto;

import java.util.List;
import java.util.Map;

public record LimitesEfectivoInformeDTO(
        List<Map<String, Object>> filas,
        Map<String, Object> resumen
) {}
