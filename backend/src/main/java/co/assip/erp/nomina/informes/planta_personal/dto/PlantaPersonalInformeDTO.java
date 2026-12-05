package co.assip.erp.nomina.informes.planta_personal.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record PlantaPersonalInformeDTO(
        String estado, List<Map<String, Object>> agencias,
        List<PlantaPersonalFilaDTO> filas, long empleados,
        long contratos, BigDecimal totalSalarios, long administrativos,
        long operativos, Map<String, Long> porAgencia,
        Map<String, Long> porTipoContrato) {
}
